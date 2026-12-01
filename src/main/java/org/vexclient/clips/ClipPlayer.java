package org.vexclient.clips;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.impl.clips.VideoTexture;

/**
 * Plays a clip inside the game: ffmpeg decodes the picture (letterboxed to a fixed size) and the
 * sound, the picture goes into a texture and the sound to the speakers, and the picture follows
 * the sound's clock so they stay together.
 */
public final class ClipPlayer {
   public static final int WIDTH = 960;
   public static final int HEIGHT = 540;
   private static final int FRAME_BYTES = WIDTH * HEIGHT * 4;
   private static final Pattern FPS = Pattern.compile("(\\d+(?:\\.\\d+)?) fps");

   public final File file;
   public final long durationMs;
   private final VideoTexture texture;
   /** The newest decoded picture that's due, waiting for the next redraw; null once shown. */
   private final AtomicReference<Frame> latest = new AtomicReference<>();
   private final ArrayBlockingQueue<byte[]> pool = new ArrayBlockingQueue<>(10);

   private Process video;
   private Process audio;
   private SourceDataLine line;
   private volatile double fps = 0.0;
   private volatile boolean videoDone;
   private int generation;

   private volatile boolean playing;
   private long startMs;
   /** Which frame (counted from startMs) is on screen; -1 before the first. */
   private volatile long shown = -1;
   private volatile long wallStart;
   private volatile long pausedAt;
   private float volume = 1.0F;

   private record Frame(byte[] pixels, long index) {
   }

   public ClipPlayer(File file) {
      this.file = file;
      this.durationMs = Clips.durationMs(file);
      this.texture = new VideoTexture(WIDTH, HEIGHT);
      this.start(0L, true);
   }

   public IdentifierRef texture() {
      return this.texture.ref();
   }

   public boolean playing() {
      return this.playing;
   }

   public boolean ended() {
      return this.videoDone && this.latest.get() == null;
   }

   /** Where playback is, in milliseconds. */
   public long position() {
      if (this.fps <= 0.0 || this.shown < 0) {
         return this.startMs;
      }
      return Math.min(this.durationMs > 0 ? this.durationMs : Long.MAX_VALUE, this.startMs + (long)(this.shown * 1000.0 / this.fps));
   }

   public void togglePlay() {
      if (this.ended()) {
         this.seek(0L);
         this.setPlaying(true);
         return;
      }
      this.setPlaying(!this.playing);
   }

   public void setPlaying(boolean play) {
      if (play == this.playing) {
         return;
      }
      this.playing = play;
      if (play) {
         this.wallStart += System.nanoTime() - this.pausedAt;
         if (this.line != null) {
            this.line.start();
         }
      } else {
         this.pausedAt = System.nanoTime();
         if (this.line != null) {
            this.line.stop();
         }
      }
   }

   public void seek(long ms) {
      long clamped = Math.max(0L, this.durationMs > 0 ? Math.min(ms, this.durationMs - 100L) : ms);
      boolean wasPlaying = this.playing;
      this.stopProcesses();
      this.start(clamped, !wasPlaying);
   }

   public void setVolume(float volume) {
      this.volume = volume;
      this.applyVolume();
   }

   public float volume() {
      return this.volume;
   }

   /**
    * Each redraw: shows the newest picture that's due. The decoding thread times the pictures
    * itself (and skips late ones), so playback keeps real speed however often the menu redraws.
    */
   public void update() {
      Frame frame = this.latest.getAndSet(null);
      if (frame != null) {
         this.texture.upload(frame.pixels());
         this.shown = frame.index();
         this.pool.offer(frame.pixels());
      }
      if (this.ended() && this.playing) {
         this.setPlaying(false);
      }
   }

   /** Seconds played since startMs: the sound's own clock if there is sound. */
   private double clock() {
      SourceDataLine l = this.line;
      if (l != null && l.isOpen()) {
         return l.getMicrosecondPosition() / 1_000_000.0;
      }
      long now = this.playing ? System.nanoTime() : this.pausedAt;
      return (now - this.wallStart) / 1e9;
   }

   private void start(long fromMs, boolean paused) {
      int gen = ++this.generation;
      this.startMs = fromMs;
      this.shown = -1;
      this.latest.set(null);
      this.videoDone = false;
      this.playing = !paused;
      this.wallStart = System.nanoTime();
      this.pausedAt = this.wallStart;
      String at = String.format(java.util.Locale.ROOT, "%.3f", fromMs / 1000.0);
      String fit = "scale=w=" + WIDTH + ":h=" + HEIGHT + ":force_original_aspect_ratio=decrease,pad=" + WIDTH + ":" + HEIGHT + ":(ow-iw)/2:(oh-ih)/2";
      try {
         // The pictures come over a local socket: Java's process pipes are far too slow for video.
         java.net.ServerSocket server = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress());
         this.video = Ffmpeg.command(List.of("-hide_banner", "-ss", at, "-i", this.file.getPath(), "-an", "-vf", fit, "-f", "rawvideo", "-pix_fmt", "rgba", "tcp://127.0.0.1:" + server.getLocalPort())).start();
         Process v = this.video;
         daemon(() -> this.readVideo(server, gen), "VexClient clip player video");
         daemon(() -> this.readInfo(v), "VexClient clip player info");
      } catch (Exception e) {
         Providers.vex.logError("Couldn't play the clip", e);
         this.videoDone = true;
      }
      try {
         this.audio = Ffmpeg.command(List.of("-hide_banner", "-loglevel", "error", "-ss", at, "-i", this.file.getPath(), "-vn", "-f", "s16le", "-ac", "2", "-ar", "48000", "pipe:1")).start();
         Process a = this.audio;
         AudioFormat format = new AudioFormat(48000.0F, 16, 2, true, false);
         SourceDataLine l = AudioSystem.getSourceDataLine(format);
         l.open(format, 48000 * 4 / 5);
         this.line = l;
         this.applyVolume();
         if (!paused) {
            l.start();
         }
         daemon(() -> this.readAudio(a, l, gen), "VexClient clip player audio");
      } catch (Exception e) {
         Providers.vex.logError("Clip sound unavailable", e);
         this.line = null;
      }
   }

   private void readInfo(Process p) {
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getErrorStream(), StandardCharsets.UTF_8))) {
         String line;
         while ((line = reader.readLine()) != null) {
            if (this.fps <= 0.0 && line.contains("Video:")) {
               Matcher m = FPS.matcher(line);
               if (m.find()) {
                  this.fps = Double.parseDouble(m.group(1));
               }
            }
         }
      } catch (Exception ignored) {
      }
      if (this.fps <= 0.0) {
         this.fps = 30.0;
      }
   }

   private void readVideo(java.net.ServerSocket server, int gen) {
      try (server; java.net.Socket socket = accept(server); DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(socket.getInputStream(), 1 << 20))) {
         for (long index = 0; gen == this.generation; ++index) {
            byte[] pixels = this.pool.poll();
            if (pixels == null) {
               pixels = new byte[FRAME_BYTES];
            }
            in.readFully(pixels);
            // Hold the picture until it's due (the first one shows straight away). A late one
            // goes out at once, replacing any older one the screen hasn't drawn yet.
            while (index > 0 && gen == this.generation) {
               double fps = this.fps;
               if (this.playing && fps > 0.0) {
                  double early = index / fps - this.clock();
                  if (early <= 0.004) {
                     break;
                  }
                  Thread.sleep(Math.max(1L, Math.min(10L, (long)(early * 1000.0) - 2L)));
               } else {
                  Thread.sleep(10L);
               }
            }
            if (gen != this.generation) {
               break;
            }
            Frame old = this.latest.getAndSet(new Frame(pixels, index));
            if (old != null) {
               this.pool.offer(old.pixels());
            }
         }
      } catch (Exception ignored) {
         // End of the clip, or stopped for a seek.
      }
      if (gen == this.generation) {
         this.videoDone = true;
         if (this.fps <= 0.0) {
            this.fps = 30.0;
         }
      }
   }

   private void readAudio(Process p, SourceDataLine l, int gen) {
      try (InputStream in = p.getInputStream()) {
         byte[] buffer = new byte[48000 * 4 / 20];
         int n;
         while (gen == this.generation && (n = in.readNBytes(buffer, 0, buffer.length)) > 0) {
            l.write(buffer, 0, n - n % 4);
         }
         if (gen == this.generation) {
            l.drain();
         }
      } catch (Exception ignored) {
      }
   }

   private void applyVolume() {
      SourceDataLine l = this.line;
      if (l != null && l.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
         FloatControl gain = (FloatControl)l.getControl(FloatControl.Type.MASTER_GAIN);
         float db = this.volume <= 0.001F ? gain.getMinimum() : (float)(20.0 * Math.log10(this.volume));
         gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
      }
   }

   private void stopProcesses() {
      ++this.generation;
      if (this.video != null) {
         this.video.destroyForcibly();
      }
      if (this.audio != null) {
         this.audio.destroyForcibly();
      }
      if (this.line != null) {
         this.line.stop();
         this.line.flush();
         this.line.close();
         this.line = null;
      }
      this.latest.set(null);
   }

   public void close() {
      this.stopProcesses();
      this.texture.close();
   }

   private static java.net.Socket accept(java.net.ServerSocket server) throws java.io.IOException {
      server.setSoTimeout(15000);
      java.net.Socket socket = server.accept();
      socket.setReceiveBufferSize(4 << 20);
      return socket;
   }

   private static void daemon(Runnable task, String name) {
      Thread t = new Thread(task, name);
      t.setDaemon(true);
      t.start();
   }
}
