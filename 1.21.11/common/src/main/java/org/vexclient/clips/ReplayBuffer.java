package org.vexclient.clips;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import org.vexclient.common.provider.Providers;

/**
 * Instant replay: while it's on, every frame of the game goes to ffmpeg, which keeps the last few
 * minutes on disk as one-second video segments that are reused in a loop. Frames are spaced to an
 * exact frame rate (a slow frame is repeated), so a segment's place in the stream says exactly
 * when it was played, which is how the audio is lined up when a clip is saved.
 */
public final class ReplayBuffer {
   private static final long NANOS = 1_000_000_000L;
   public static final double SEGMENT_SECONDS = 1.0;
   private static volatile Session session;
   private static String settings = "";
   private static long retryAt;
   private static volatile String lastError = "";

   private ReplayBuffer() {
   }

   public static boolean active() {
      Session s = session;
      return s != null && s.alive;
   }

   public static Session session() {
      return session;
   }

   public static String lastError() {
      return lastError;
   }

   /** Seconds recorded so far, up to the clip length. */
   public static double bufferedSeconds() {
      Session s = session;
      if (s == null) {
         return 0.0;
      }
      return Math.min(ClipConfig.length.value, (System.nanoTime() - s.startNs) / (double)NANOS);
   }

   /** Each client tick: starts, stops or restarts recording to match the settings. */
   public static void update() {
      boolean wanted = ClipConfig.recording.value && !ClipTuner.running();
      if (wanted) {
         Ffmpeg.ensure();
      }
      Session s = session;
      String now = signature();
      boolean restart = s != null && (!s.alive || s.resized || !now.equals(settings));
      if (s != null && (!wanted || restart)) {
         stop();
         s = null;
      }
      if (wanted && s == null && Ffmpeg.ready() && System.currentTimeMillis() >= retryAt) {
         int[] size = windowSize();
         if (size[0] > 0 && size[1] > 0) {
            try {
               settings = now;
               session = new Session(size[0], size[1]);
               lastError = "";
            } catch (Exception e) {
               Providers.vex.logError("Couldn't start instant replay", e);
               lastError = e.getMessage() == null ? e.toString() : e.getMessage();
               retryAt = System.currentTimeMillis() + 5000L;
            }
         }
      }
   }

   public static synchronized void stop() {
      Session s = session;
      session = null;
      if (s != null) {
         s.close();
      }
   }

   private static String signature() {
      return ClipConfig.length.value + "|" + ClipConfig.resolution.value + "|" + ClipConfig.fps.value + "|" + ClipConfig.quality.value + "|" + ClipConfig.encoder.value + "|" + ClipConfig.codec.value + "|" + ClipConfig.audio.value + "|" + ClipConfig.microphone.value;
   }

   /** The game window's framebuffer size, set by the frame grabber. */
   private static volatile int windowWidth;
   private static volatile int windowHeight;

   /** The game's frame size in pixels, as last drawn. */
   public static int windowWidth() {
      return windowWidth;
   }

   public static int windowHeight() {
      return windowHeight;
   }

   private static int[] windowSize() {
      return new int[]{windowWidth, windowHeight};
   }

   // ---------------- Frames, from the render thread ----------------

   /** Whether a frame should be captured now (recording, and it's time for the next one). */
   public static boolean wantsFrame(int width, int height) {
      windowWidth = width;
      windowHeight = height;
      Session s = session;
      if (s == null || !s.alive) {
         return false;
      }
      if (width != s.inWidth || height != s.inHeight) {
         s.resized = true;
         return false;
      }
      long now = System.nanoTime();
      if (now < s.nextCaptureNs) {
         return false;
      }
      long interval = NANOS / s.fps;
      s.nextCaptureNs = Math.max(s.nextCaptureNs + interval, now - interval);
      return true;
   }

   /** A captured frame (RGBA, bottom row first, already scaled to the output size on the GPU) finished copying. */
   public static void frameReady(ByteBuffer pixels, int width, int height, long timeNs) {
      Session s = session;
      if (s == null || !s.alive || width != s.outWidth || height != s.outHeight) {
         return;
      }
      byte[] buffer = s.pool.poll();
      if (buffer == null) {
         buffer = new byte[s.frameBytes];
      }
      pixels.position(0);
      pixels.get(buffer, 0, Math.min(s.frameBytes, pixels.remaining()));
      if (!s.queue.offer(new Frame(buffer, timeNs))) {
         // The encoder is behind; this frame is skipped and the last one repeated instead.
         s.pool.offer(buffer);
      }
   }

   private record Frame(byte[] pixels, long timeNs) {
   }

   /** A finished segment: its file and where it sits in the stream, in frames. */
   public record Segment(File file, long startFrame, long endFrame) {
   }

   public static final class Session {
      public final long startNs;
      public final int fps;
      public final int inWidth;
      public final int inHeight;
      public final int outWidth;
      public final int outHeight;
      public final File dir;
      public final String encoder;
      final int frameBytes;
      final int wrap;
      final ArrayBlockingQueue<Frame> queue = new ArrayBlockingQueue<>(3);
      final ConcurrentLinkedQueue<byte[]> pool = new ConcurrentLinkedQueue<>();
      volatile boolean alive = true;
      volatile boolean resized;
      volatile long nextCaptureNs;
      private final Process ffmpeg;
      /** Frames go to ffmpeg over a local socket: Java's process pipes are far too slow for video. */
      private final java.net.ServerSocket server;
      private volatile java.net.Socket socket;
      private final List<String> log = new ArrayList<>();
      /** When the first frame was captured: time 0 of the video stream. -1 until then. */
      private volatile long originNs = -1;
      private MkvFrameWriter frames;
      public final AudioTrack gameAudio;
      public final AudioTrack micAudio;

      Session(int width, int height) throws IOException {
         this.fps = ClipConfig.fps();
         this.inWidth = width;
         this.inHeight = height;
         int target = ClipConfig.targetHeight();
         int outH = target <= 0 || target >= height ? height : target;
         int outW = (int)Math.round((double)width * outH / height);
         this.outWidth = outW & ~1;
         this.outHeight = outH & ~1;
         // Frames arrive already scaled to the output size (the graphics card does it), so only
         // those pixels are copied off the card, through the game and to ffmpeg.
         this.frameBytes = this.outWidth * this.outHeight * 4;
         this.wrap = ClipConfig.length.value + 8;
         this.encoder = Ffmpeg.videoEncoder();
         this.dir = new File(Providers.vex.getClient().getRunDirectory(), "vexclient/replay");
         clean(this.dir);
         Files.createDirectories(this.dir.toPath());

         this.server = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress());
         List<String> args = new ArrayList<>(List.of("-hide_banner", "-loglevel", "error", "-y",
            "-f", "matroska", "-i", "tcp://127.0.0.1:" + this.server.getLocalPort()));
         args.addAll(List.of("-vf", "vflip", "-fps_mode", "cfr", "-r", String.valueOf(this.fps)));
         args.addAll(Ffmpeg.encoderArgs(this.encoder, ClipConfig.bitrateKbps(this.outWidth, this.outHeight), this.fps));
         args.addAll(List.of("-force_key_frames", "expr:gte(t,n_forced*" + SEGMENT_SECONDS + ")",
            "-f", "segment", "-segment_time", String.valueOf(SEGMENT_SECONDS), "-segment_format", "mpegts",
            "-segment_wrap", String.valueOf(this.wrap), "-segment_list", "segments.csv", "-segment_list_type", "csv",
            "-reset_timestamps", "1", "seg_%04d.ts"));
         ProcessBuilder builder = Ffmpeg.command(args);
         builder.directory(this.dir);
         this.ffmpeg = builder.start();
         this.ffmpeg.getOutputStream().close();
         this.startNs = System.nanoTime();
         this.nextCaptureNs = this.startNs;

         AudioTrack game = null;
         if (ClipConfig.audio.value != 2) {
            game = new AudioTrack(ClipConfig.audio.value == 0 ? "game" : "system", this.startNs, ClipConfig.length.value + 15);
            game.start();
         }
         this.gameAudio = game;
         AudioTrack mic = null;
         if (ClipConfig.microphone.value) {
            mic = new AudioTrack("mic", this.startNs, ClipConfig.length.value + 15);
            mic.start();
         }
         this.micAudio = mic;

         Thread errors = new Thread(this::readLog, "VexClient replay log");
         errors.setDaemon(true);
         errors.start();
         Thread writer = new Thread(this::write, "VexClient replay encoder");
         writer.setDaemon(true);
         writer.start();
         Providers.vex.logInfo("Instant replay started: " + width + "x" + height + " -> " + this.outWidth + "x" + this.outHeight + " @ " + this.fps + " fps with " + this.encoder);
      }

      private void readLog() {
         try (BufferedReader reader = new BufferedReader(new InputStreamReader(this.ffmpeg.getErrorStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
               synchronized (this.log) {
                  this.log.add(line);
                  if (this.log.size() > 20) {
                     this.log.remove(0);
                  }
               }
               Providers.vex.logInfo("Replay ffmpeg: " + line);
            }
         } catch (IOException ignored) {
         }
      }

      private void write() {
         try {
            this.server.setSoTimeout(15000);
            java.net.Socket s = this.server.accept();
            s.setSendBufferSize(8 << 20);
            s.setTcpNoDelay(true);
            this.socket = s;
            this.frames = new MkvFrameWriter(new java.io.BufferedOutputStream(s.getOutputStream(), 1 << 20), this.outWidth, this.outHeight);
            while (this.alive) {
               Frame frame = this.queue.poll(250L, TimeUnit.MILLISECONDS);
               if (frame == null) {
                  if (!this.ffmpeg.isAlive()) {
                     throw new IOException("ffmpeg stopped");
                  }
                  continue;
               }
               if (this.originNs < 0) {
                  this.originNs = frame.timeNs();
               }
               // Each frame goes with the moment it was captured; ffmpeg turns that into a
               // steady frame rate, so the video always plays at real speed.
               long ms = (frame.timeNs() - this.originNs) / 1_000_000L;
               this.frames.write(ms, frame.pixels(), this.frameBytes);
               this.pool.offer(frame.pixels());
            }
         } catch (Exception e) {
            if (this.alive) {
               String why = this.lastLog();
               Providers.vex.logError("Instant replay stopped: " + why, e);
               lastError = why.isEmpty() ? "The encoder stopped" : why;
               retryAt = System.currentTimeMillis() + 5000L;
            }
            this.alive = false;
         }
      }

      private String lastLog() {
         synchronized (this.log) {
            return this.log.isEmpty() ? "" : this.log.get(this.log.size() - 1);
         }
      }

      /** Which frame of the stream a moment belongs to. */
      private long frameAt(long timeNs) {
         long origin = this.originNs;
         return origin < 0 ? -1 : Math.round((double)(timeNs - origin) * this.fps / NANOS);
      }

      /** When a frame of the stream was played (nanoTime). */
      public long timeOf(long frame) {
         long origin = this.originNs < 0 ? this.startNs : this.originNs;
         return origin + frame * NANOS / this.fps;
      }

      /** The finished segments still on disk, oldest first. */
      public List<Segment> segments() {
         List<Segment> all = new ArrayList<>();
         try {
            File list = new File(this.dir, "segments.csv");
            if (!list.isFile()) {
               return all;
            }
            for (String line : Files.readAllLines(list.toPath(), StandardCharsets.UTF_8)) {
               String[] parts = line.split(",");
               if (parts.length >= 3) {
                  long start = Math.round(Double.parseDouble(parts[1]) * this.fps);
                  long end = Math.round(Double.parseDouble(parts[2]) * this.fps);
                  all.add(new Segment(new File(this.dir, parts[0]), start, end));
               }
            }
         } catch (Exception e) {
            Providers.vex.logError("Couldn't read the replay segment list", e);
         }
         // Older entries' files have been reused for newer segments; keep a safety margin too.
         int keep = Math.max(0, this.wrap - 3);
         return all.size() > keep ? new ArrayList<>(all.subList(all.size() - keep, all.size())) : all;
      }

      /** The newest frame that's safely in a finished segment, or -1. */
      public long finishedUpTo() {
         List<Segment> segments = this.segments();
         return segments.isEmpty() ? -1 : segments.get(segments.size() - 1).endFrame();
      }

      public long frameNow() {
         return this.frameAt(System.nanoTime());
      }

      void close() {
         this.alive = false;
         if (this.gameAudio != null) {
            this.gameAudio.stop();
         }
         if (this.micAudio != null) {
            this.micAudio.stop();
         }
         try {
            java.net.Socket s = this.socket;
            if (s != null) {
               s.getOutputStream().flush();
               s.shutdownOutput();
               s.close();
            }
            this.server.close();
         } catch (IOException ignored) {
         }
         try {
            if (!this.ffmpeg.waitFor(3, TimeUnit.SECONDS)) {
               this.ffmpeg.destroyForcibly();
            }
         } catch (InterruptedException e) {
            this.ffmpeg.destroyForcibly();
         }
         this.queue.clear();
         this.pool.clear();
      }
   }

   private static void clean(File dir) {
      File[] files = dir.listFiles();
      if (files != null) {
         for (File f : files) {
            if (f.isFile()) {
               f.delete();
            }
         }
      }
   }

   static {
      Runtime.getRuntime().addShutdownHook(new Thread(ReplayBuffer::stop));
   }
}
