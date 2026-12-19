package org.vexclient.clips;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import org.vexclient.common.provider.Providers;

/**
 * One recorded audio source (the game, the desktop, or the microphone), kept as the last few
 * minutes of 48 kHz stereo on the same clock as the video frames ({@link System#nanoTime()}).
 * The audio comes from a small PowerShell helper using Windows' own audio capture.
 */
public final class AudioTrack {
   public static final int RATE = 48000;
   private static final long NANOS = 1_000_000_000L;
   private static Path script;

   private final String mode;
   private final long baseNs;
   private final short[] ring;
   private final int capacity;
   private Process process;
   private volatile boolean running;
   /** One past the newest frame written, on this track's frame timeline; -1 before any. */
   private long end = -1;
   private volatile String status = "";
   private boolean loggedLatency;

   /** @param mode "game", "system" or "mic" */
   public AudioTrack(String mode, long baseNs, int seconds) {
      this.mode = mode;
      this.baseNs = baseNs;
      this.capacity = RATE * seconds;
      this.ring = new short[this.capacity * 2];
   }

   public String status() {
      return this.status;
   }

   public static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   public void start() {
      if (!supported()) {
         return;
      }
      this.running = true;
      Thread thread = new Thread(this::run, "VexClient clip audio (" + this.mode + ")");
      thread.setDaemon(true);
      thread.start();
   }

   public void stop() {
      this.running = false;
      Process p = this.process;
      if (p != null) {
         p.destroyForcibly();
      }
   }

   private void run() {
      int failures = 0;
      while (this.running && failures < 5) {
         try {
            Path helper = helper();
            ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-ExecutionPolicy", "Bypass", "-File", helper.toString(), this.mode, String.valueOf(ProcessHandle.current().pid()));
            Process p = builder.start();
            this.process = p;
            Thread errors = new Thread(() -> this.readStatus(p.getErrorStream()), "VexClient clip audio status");
            errors.setDaemon(true);
            errors.start();
            this.readPackets(p.getInputStream());
         } catch (EOFException e) {
            // The helper stopped; start it again below unless we're stopping.
         } catch (Exception e) {
            Providers.vex.logError("Clip audio (" + this.mode + ") stopped", e);
         }
         if (this.running) {
            ++failures;
            try {
               Thread.sleep(1000L);
            } catch (InterruptedException e) {
               return;
            }
         }
      }
   }

   private void readStatus(InputStream in) {
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
         String line;
         while ((line = reader.readLine()) != null) {
            this.status = line;
            Providers.vex.logInfo("Clip audio (" + this.mode + "): " + line);
         }
      } catch (Exception ignored) {
      }
   }

   private void readPackets(InputStream raw) throws Exception {
      DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw, 1 << 16));
      byte[] header = new byte[12];
      byte[] data = new byte[RATE * 4];
      short[] samples = new short[RATE * 2];
      while (this.running) {
         in.readFully(header);
         long time100ns = le64(header, 0);
         int frames = le32(header, 8);
         if (frames < 0 || frames > RATE * 10) {
            throw new IllegalStateException("bad audio packet");
         }
         int bytes = frames * 4;
         if (bytes > data.length) {
            data = new byte[bytes];
            samples = new short[frames * 2];
         }
         in.readFully(data, 0, bytes);
         for (int i = 0; i < frames * 2; ++i) {
            samples[i] = (short)(data[i * 2] & 0xFF | data[i * 2 + 1] << 8);
         }
         // Windows' timestamps and System.nanoTime() both count from the same performance counter.
         long timeNs = time100ns * 100L;
         long now = System.nanoTime();
         if (!this.loggedLatency) {
            this.loggedLatency = true;
            Providers.vex.logInfo("Clip audio (" + this.mode + "): first sound arrived " + (now - timeNs) / 1_000_000L + " ms after it played");
         }
         if (Math.abs(now - timeNs) > 5 * NANOS) {
            timeNs = now - (long)frames * NANOS / RATE;
         }
         this.write(Math.floorDiv((timeNs - this.baseNs) * RATE, NANOS), samples, frames);
      }
   }

   private synchronized void write(long start, short[] samples, int frames) {
      // Close tiny gaps or overlaps from timestamp rounding, so playback stays smooth.
      if (this.end >= 0 && Math.abs(start - this.end) < RATE / 100) {
         start = this.end;
      }
      if (this.end >= 0 && start > this.end) {
         // Nothing was playing in between: silence.
         long from = Math.max(this.end, start - this.capacity);
         for (long f = from; f < start; ++f) {
            int i = (int)Math.floorMod(f, (long)this.capacity) * 2;
            this.ring[i] = 0;
            this.ring[i + 1] = 0;
         }
      }
      for (int k = 0; k < frames; ++k) {
         int i = (int)Math.floorMod(start + k, (long)this.capacity) * 2;
         this.ring[i] = samples[k * 2];
         this.ring[i + 1] = samples[k * 2 + 1];
      }
      this.end = Math.max(this.end, start + frames);
   }

   /** Adds this track's audio from time fromNs, times volume, into mix (interleaved stereo, int). */
   public synchronized void mixInto(int[] mix, long fromNs, float volume) {
      long start = Math.floorDiv((fromNs - this.baseNs) * RATE, NANOS);
      int frames = mix.length / 2;
      long oldest = this.end - this.capacity;
      for (int k = 0; k < frames; ++k) {
         long f = start + k;
         if (this.end < 0 || f < oldest || f >= this.end) {
            continue;
         }
         int i = (int)Math.floorMod(f, (long)this.capacity) * 2;
         mix[k * 2] += (int)(this.ring[i] * volume);
         mix[k * 2 + 1] += (int)(this.ring[i + 1] * volume);
      }
   }

   private static synchronized Path helper() throws Exception {
      if (script == null || !Files.exists(script)) {
         Path dir = Files.createTempDirectory("vexclient-clips");
         script = dir.resolve("audio.ps1");
         try (InputStream in = AudioTrack.class.getResourceAsStream("/assets/vexclient/clips/audio.ps1")) {
            Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
         }
         script.toFile().deleteOnExit();
         dir.toFile().deleteOnExit();
      }
      return script;
   }

   private static long le64(byte[] b, int o) {
      long v = 0;
      for (int i = 7; i >= 0; --i) {
         v = v << 8 | (b[o + i] & 0xFFL);
      }
      return v;
   }

   private static int le32(byte[] b, int o) {
      return b[o] & 0xFF | (b[o + 1] & 0xFF) << 8 | (b[o + 2] & 0xFF) << 16 | (b[o + 3] & 0xFF) << 24;
   }
}
