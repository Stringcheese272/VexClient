package org.vexclient.media;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

/**
 * What's playing on the computer, with play/pause/skip controls. On Windows this talks to the system
 * media controls (the ones in the volume flyout) through a small PowerShell helper, so it works with
 * Spotify, browsers and most other players. The helper only runs while something is showing it.
 */
public final class MediaSession {
   public static final boolean SUPPORTED = System.getProperty("os.name", "").toLowerCase().startsWith("windows");
   private static final long IDLE_STOP_MS = 30_000L;
   private static final long DEMAND_MS = 3_000L;
   private static final LinkedBlockingQueue<String> COMMANDS = new LinkedBlockingQueue<>();
   /** Album covers as textures, most recent last. Only the last few are kept; older ones are freed. */
   private static final int MAX_ART = 6;
   private static final java.util.LinkedHashMap<String, IdentifierRef> ART = new java.util.LinkedHashMap<>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, IdentifierRef> eldest) {
         if (this.size() > MAX_ART) {
            Providers.vex.releaseTexture(eldest.getValue());
            return true;
         }
         return false;
      }
   };
   private static volatile Track current;
   private static volatile long lastDemand;
   /** How long after a play/pause click the button trusts the click over what the player reports. */
   private static final long TOGGLE_GRACE_MS = 1500L;
   /** The play state the last click asked for, kept until the player agrees or the grace time runs out. */
   private static volatile Boolean expectedPlaying;
   /** After a seek: where the song should be, until the player reports something close to it. */
   private static final long SEEK_GRACE_MS = 2500L;
   private static volatile long expectedPosition = -1L;
   private static volatile long expectedPositionAt;
   private static volatile long expectedPositionUntil;
   private static volatile long expectedUntil;
   /** The playing app's volume in Windows' mixer (0..1), or -1 when it can't be changed. */
   private static volatile float volume = -1.0F;
   /** A volume waiting to be sent; only the newest counts, so dragging doesn't queue up commands. */
   private static volatile float pendingVolume = Float.NaN;
   /** After a volume change: keep showing it for a moment, until the mixer reports it. */
   private static volatile long volumeSetUntil;
   private static final String VOLUME_COMMAND = "<set volume>";
   private static Thread worker;
   private static Process process;
   private static BufferedWriter toHelper;
   private static BufferedReader fromHelper;
   private static Path workDir;

   private MediaSession() {
   }

   public record Track(String title, String artist, String app, boolean playing, long positionMs, long durationMs, long sampledAt, IdentifierRef art) {
      /** Playback position now, counting the time since the player last reported it. */
      public long position() {
         long position = this.positionMs;
         if (this.playing) {
            position += System.currentTimeMillis() - this.sampledAt;
         }
         return this.durationMs > 0 ? Math.max(0, Math.min(position, this.durationMs)) : Math.max(0, position);
      }

      public float progress() {
         return this.durationMs > 0 ? (float)this.position() / (float)this.durationMs : 0.0F;
      }
   }

   /** The current track, or null when nothing is playing. Calling this keeps the helper running. */
   public static Track current() {
      demand();
      return current;
   }

   public static void togglePlayPause() {
      command("toggle");
      Track track = current;
      if (track != null) {
         // Flip the button straight away, and keep it flipped until the player catches up: a poll
         // that was already on its way (or the player's own delay) still reports the old state.
         boolean playing = !track.playing();
         expectedPlaying = playing;
         expectedUntil = System.currentTimeMillis() + TOGGLE_GRACE_MS;
         current = withPlaying(track, playing);
      }
   }

   /** A freshly polled track, unless it still shows the position from before a seek. */
   private static Track settlePosition(Track polled) {
      long expected = expectedPosition;
      if (expected < 0 || polled == null) {
         return polled;
      }
      long now = System.currentTimeMillis();
      long shouldBe = expected + (polled.playing() ? now - expectedPositionAt : 0L);
      if (now > expectedPositionUntil || Math.abs(polled.position() - shouldBe) < 1500L) {
         expectedPosition = -1L;
         return polled;
      }
      return new Track(polled.title(), polled.artist(), polled.app(), polled.playing(), shouldBe, polled.durationMs(), now, polled.art());
   }

   private static Track withPlaying(Track track, boolean playing) {
      return new Track(track.title(), track.artist(), track.app(), playing, track.position(), track.durationMs(), System.currentTimeMillis(), track.art());
   }

   /** A freshly polled track, unless it contradicts a play/pause click the player hasn't caught up with yet. */
   private static Track settle(Track polled) {
      polled = settlePosition(polled);
      Boolean expected = expectedPlaying;
      if (expected == null || polled == null) {
         return polled;
      }
      if (polled.playing() == expected || System.currentTimeMillis() > expectedUntil) {
         expectedPlaying = null;
         return polled;
      }
      return withPlaying(polled, expected);
   }

   public static void next() {
      command("next");
   }

   /** Jumps to this point in the current song (milliseconds). */
   public static void seek(long positionMs) {
      Track track = current;
      if (track == null) {
         return;
      }
      long target = track.durationMs() > 0 ? Math.max(0, Math.min(positionMs, track.durationMs())) : Math.max(0, positionMs);
      command("seek " + target);
      // Show the new position straight away; players can take a moment to report it.
      expectedPosition = target;
      expectedPositionAt = System.currentTimeMillis();
      expectedPositionUntil = expectedPositionAt + SEEK_GRACE_MS;
      current = new Track(track.title(), track.artist(), track.app(), track.playing(), target, track.durationMs(), expectedPositionAt, track.art());
   }

   /** The playing app's volume (0..1), or -1 when the app has no volume Windows lets us change. */
   public static float volume() {
      return volume;
   }

   /** Sets the playing app's own volume, the same as its slider in Windows' volume mixer. */
   public static void setVolume(float level) {
      level = Math.max(0.0F, Math.min(1.0F, level));
      volume = level;
      volumeSetUntil = System.currentTimeMillis() + 1500L;
      boolean queued = !Float.isNaN(pendingVolume);
      pendingVolume = level;
      if (!queued) {
         command(VOLUME_COMMAND);
      }
   }

   public static void previous() {
      command("prev");
   }

   public static String formatTime(long ms) {
      long seconds = Math.max(0, ms / 1000);
      return seconds / 60 + ":" + String.format("%02d", seconds % 60);
   }

   private static void command(String command) {
      demand();
      COMMANDS.offer(command);
   }

   private static synchronized void demand() {
      lastDemand = System.currentTimeMillis();
      if (SUPPORTED && (worker == null || !worker.isAlive())) {
         worker = new Thread(MediaSession::run, "VexClient media");
         worker.setDaemon(true);
         worker.start();
      }
   }

   private static void run() {
      while (true) {
         try {
            long idle = System.currentTimeMillis() - lastDemand;
            if (idle > IDLE_STOP_MS) {
               stopHelper();
               current = null;
               return;
            }
            String command = COMMANDS.poll(idle > DEMAND_MS ? 2000 : 750, TimeUnit.MILLISECONDS);
            if (idle > DEMAND_MS && command == null) {
               continue;
            }
            if (!ensureHelper()) {
               Thread.sleep(5000);
               continue;
            }
            if (VOLUME_COMMAND.equals(command)) {
               float level = pendingVolume;
               pendingVolume = Float.NaN;
               command = Float.isNaN(level) ? null : String.format(java.util.Locale.ROOT, "volume %.3f", level);
            }
            if (command != null) {
               send(command);
               Thread.sleep(150);
            }
            send("poll");
            String line = fromHelper.readLine();
            if (line == null) {
               stopHelper();
               continue;
            }
            current = settle(parse(line));
         } catch (InterruptedException e) {
            stopHelper();
            return;
         } catch (Exception e) {
            Providers.vex.logError("Media controls stopped working, restarting them", e);
            stopHelper();
         }
      }
   }

   private static Track parse(String line) {
      JsonObject json = JsonParser.parseString(line.replace("FEFF", "").trim()).getAsJsonObject();
      if (!json.has("active") || !json.get("active").getAsBoolean()) {
         return null;
      }
      String title = string(json, "title");
      if (title.isEmpty()) {
         return null;
      }
      long updated = json.get("updated").getAsLong();
      long now = json.get("now").getAsLong();
      boolean playing = json.get("playing").getAsBoolean();
      long position = json.get("position").getAsLong();
      // Players only report the position now and then; carry it forward to when it was read.
      if (playing && updated > 0 && now > updated) {
         position += now - updated;
      }
      if (json.has("volume") && System.currentTimeMillis() > volumeSetUntil && Float.isNaN(pendingVolume)) {
         volume = json.get("volume").getAsFloat();
      }
      return new Track(title, string(json, "artist"), string(json, "app"), playing, position, json.get("duration").getAsLong(), System.currentTimeMillis(), art(string(json, "art")));
   }

   private static String string(JsonObject json, String key) {
      return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : "";
   }

   private static IdentifierRef art(String path) {
      if (path.isEmpty()) {
         return null;
      }
      IdentifierRef cached = ART.get(path);
      if (cached != null) {
         return cached;
      }
      IdentifierRef texture = null;
      try {
         BufferedImage image = ImageIO.read(new File(path));
         if (image != null) {
            texture = IdentifierRef.ofVex("media_art/" + Integer.toHexString(path.hashCode()));
            Providers.vex.registerBufferedImageTexture(texture, image);
         }
      } catch (Exception e) {
         Providers.vex.logError("Couldn't load album art", e);
      }
      if (texture != null) {
         // Failures aren't remembered, so a cover that wasn't ready yet loads on the next try.
         ART.put(path, texture);
      }
      return texture;
   }

   private static void send(String line) throws Exception {
      toHelper.write(line);
      toHelper.newLine();
      toHelper.flush();
   }

   private static boolean ensureHelper() {
      if (process != null && process.isAlive()) {
         return true;
      }
      stopHelper();
      try {
         if (workDir == null) {
            workDir = Files.createTempDirectory("vexclient-media");
         }
         Path script = workDir.resolve("media.ps1");
         try (InputStream in = MediaSession.class.getResourceAsStream("/assets/vexclient/media/media.ps1")) {
            Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
         }
         process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-ExecutionPolicy", "Bypass", "-File", script.toString(), workDir.toString())
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start();
         toHelper = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
         fromHelper = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
         return true;
      } catch (Exception e) {
         Providers.vex.logError("Couldn't start media controls", e);
         process = null;
         return false;
      }
   }

   private static synchronized void stopHelper() {
      if (process != null) {
         try {
            send("quit");
         } catch (Exception ignored) {
         }
         process.destroy();
         process = null;
      }
   }

   static {
      Runtime.getRuntime().addShutdownHook(new Thread(MediaSession::stopHelper));
   }
}
