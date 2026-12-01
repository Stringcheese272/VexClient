package org.vexclient.clips;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.ConfigManager;
import org.vexclient.config.Theme;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** Clipping: hotkeys, the clips folder, and what the Clips page lists. */
public final class Clips {
   private static final Map<String, IdentifierRef> THUMBNAILS = new ConcurrentHashMap<>();
   private static final Map<String, Long> DURATIONS = new ConcurrentHashMap<>();
   private static volatile List<Clip> library;
   private static boolean saveWasDown;
   private static boolean toggleWasDown;

   /** One clip in the folder. */
   public record Clip(File file, String name, long sizeBytes, long modified, long durationMs) {
   }

   private Clips() {
   }

   public static File folder() {
      return new File(Providers.vex.getClient().getRunDirectory(), "clips");
   }

   private static File thumbnailFolder() {
      return new File(folder(), ".thumbnails");
   }

   /** The game's frame rate while actually playing (no menu open), averaged; 0 until known. */
   private static double gameplayFps;

   public static int gameplayFps() {
      return (int)Math.round(gameplayFps);
   }

   /** Each client tick. */
   public static void tick() {
      ReplayBuffer.update();
      Minecraft client = Minecraft.getInstance();
      if (client.level != null && org.vexclient.impl.ui.Screens.current() == null) {
         int fps = client.getFps();
         if (fps > 0) {
            gameplayFps = gameplayFps <= 0.0 ? fps : gameplayFps * 0.995 + fps * 0.005;
         }
      }
      boolean typing = org.vexclient.impl.ui.Screens.current() instanceof ChatScreen;
      boolean save = !typing && ClipConfig.saveKey.isKeyPressed();
      if (save && !saveWasDown) {
         ClipSaver.save();
      }
      saveWasDown = save;
      boolean toggle = !typing && org.vexclient.impl.ui.Screens.current() == null && ClipConfig.toggleKey.isKeyPressed();
      if (toggle && !toggleWasDown) {
         setRecording(!ClipConfig.recording.value);
         notify(ClipConfig.recording.value ? "Instant replay on" : "Instant replay off", ClipConfig.recording.value ? "Press your save clip key to keep the last " + ClipConfig.length.value + " seconds" : "Nothing is being recorded");
      }
      toggleWasDown = toggle;
   }

   public static void setRecording(boolean on) {
      ClipConfig.recording.value = on;
      ConfigManager.save();
      if (on) {
         Ffmpeg.ensure();
      }
   }

   static void notify(String title, String message) {
      Providers.vex.showWarning(title, message);
   }

   /** A clip was just written. */
   static void saved(File clip) {
      library = null;
      long ms = durationMs(clip);
      if (ClipConfig.savedToast.value) {
         notify("Clip saved", clip.getName() + (ms > 0 ? " · " + formatTime(ms) : ""));
      }
      if (ClipConfig.savedSound.value) {
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4F)));
      }
      enforceStorageLimit();
   }

   // ---------------- The library ----------------

   /** Clips in the folder, newest first. Cached until something changes. */
   public static List<Clip> library() {
      List<Clip> cached = library;
      if (cached != null) {
         return cached;
      }
      File[] files = folder().listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".mp4"));
      List<Clip> clips = new ArrayList<>();
      if (files != null) {
         for (File f : files) {
            clips.add(new Clip(f, f.getName().substring(0, f.getName().length() - 4), f.length(), f.lastModified(), durationMs(f)));
         }
      }
      clips.sort(Comparator.comparingLong(Clip::modified).reversed());
      library = clips;
      return clips;
   }

   public static void refresh() {
      library = null;
   }

   public static long totalBytes() {
      return library().stream().mapToLong(Clip::sizeBytes).sum();
   }

   public static boolean delete(Clip clip) {
      boolean ok = clip.file().delete();
      new File(thumbnailFolder(), clip.file().getName() + ".jpg").delete();
      IdentifierRef texture = THUMBNAILS.remove(clip.file().getPath());
      if (texture != null) {
         Providers.vex.releaseTexture(texture);
      }
      DURATIONS.remove(clip.file().getPath());
      library = null;
      return ok;
   }

   /** Renames a clip (not its extension). Returns the new file, or null if that didn't work. */
   public static File rename(Clip clip, String name) {
      String clean = name.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
      if (clean.isEmpty()) {
         return null;
      }
      File target = new File(clip.file().getParentFile(), clean + ".mp4");
      if (target.exists() || !clip.file().renameTo(target)) {
         return null;
      }
      File oldThumb = new File(thumbnailFolder(), clip.file().getName() + ".jpg");
      oldThumb.renameTo(new File(thumbnailFolder(), target.getName() + ".jpg"));
      IdentifierRef texture = THUMBNAILS.remove(clip.file().getPath());
      if (texture != null) {
         Providers.vex.releaseTexture(texture);
      }
      library = null;
      return target;
   }

   private static void enforceStorageLimit() {
      long limit = ClipConfig.storageLimit.value * 1024L * 1024L * 1024L;
      if (limit <= 0) {
         return;
      }
      List<Clip> clips = new ArrayList<>(library());
      long total = clips.stream().mapToLong(Clip::sizeBytes).sum();
      // Oldest first, but never the clip that was just saved.
      for (int i = clips.size() - 1; i > 0 && total > limit; --i) {
         total -= clips.get(i).sizeBytes();
         delete(clips.get(i));
      }
   }

   // ---------------- Opening things ----------------

   private static boolean windows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   /** Opens the clips folder, with this clip selected if there is one. */
   public static void showInFolder(File clip) {
      try {
         File folder = folder();
         folder.mkdirs();
         if (windows()) {
            if (clip != null && clip.isFile()) {
               new ProcessBuilder("explorer.exe", "/select," + clip.getAbsolutePath()).start();
            } else {
               new ProcessBuilder("explorer.exe", folder.getAbsolutePath()).start();
            }
         } else {
            String opener = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac") ? "open" : "xdg-open";
            new ProcessBuilder(opener, folder.getAbsolutePath()).start();
         }
      } catch (Exception e) {
         Providers.vex.logError("Couldn't open the clips folder", e);
      }
   }

   /** Opens a clip in the computer's own video player. */
   public static void openExternally(File clip) {
      try {
         if (windows()) {
            new ProcessBuilder("explorer.exe", clip.getAbsolutePath()).start();
         } else {
            String opener = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac") ? "open" : "xdg-open";
            new ProcessBuilder(opener, clip.getAbsolutePath()).start();
         }
      } catch (Exception e) {
         Providers.vex.logError("Couldn't open the clip", e);
      }
   }

   // ---------------- Thumbnails and durations ----------------

   static void makeThumbnail(File clip) {
      try {
         File out = new File(thumbnailFolder(), clip.getName() + ".jpg");
         out.getParentFile().mkdirs();
         hide(thumbnailFolder());
         long ms = durationMs(clip);
         String at = String.format(Locale.ROOT, "%.2f", Math.min(1.0, ms / 2000.0));
         Ffmpeg.run(List.of("-hide_banner", "-loglevel", "error", "-y", "-ss", at, "-i", clip.getPath(), "-frames:v", "1", "-vf", "scale=320:-2", "-q:v", "4", out.getPath()), 30);
      } catch (Exception e) {
         Providers.vex.logError("Couldn't make a clip thumbnail", e);
      }
   }

   private static void hide(File folder) {
      if (windows()) {
         try {
            java.nio.file.Files.setAttribute(folder.toPath(), "dos:hidden", true);
         } catch (Exception ignored) {
         }
      }
   }

   private static final java.util.Set<String> THUMBNAILS_LOADING = ConcurrentHashMap.newKeySet();

   /** The clip's thumbnail texture, or null while it's being made or loaded. */
   public static IdentifierRef thumbnail(Clip clip) {
      String key = clip.file().getPath();
      IdentifierRef texture = THUMBNAILS.get(key);
      if (texture != null || !Ffmpeg.ready() || !THUMBNAILS_LOADING.add(key)) {
         return texture;
      }
      Thread thread = new Thread(() -> {
         try {
            File jpg = new File(thumbnailFolder(), clip.file().getName() + ".jpg");
            if (!jpg.isFile()) {
               makeThumbnail(clip.file());
            }
            BufferedImage image = jpg.isFile() ? ImageIO.read(jpg) : null;
            if (image != null) {
               IdentifierRef ref = IdentifierRef.ofVex("clip_thumbnails/" + Integer.toHexString(key.hashCode()) + "_" + Long.toHexString(clip.modified()));
               Providers.vex.registerBufferedImageTexture(ref, image);
               THUMBNAILS.put(key, ref);
            }
         } catch (Exception e) {
            Providers.vex.logError("Couldn't load a clip thumbnail", e);
         } finally {
            THUMBNAILS_LOADING.remove(key);
         }
      }, "VexClient clip thumbnail");
      thread.setDaemon(true);
      thread.start();
      return null;
   }

   /** Length of an MP4, read from its movie header; 0 if it can't be read. */
   public static long durationMs(File file) {
      Long cached = DURATIONS.get(file.getPath());
      if (cached != null) {
         return cached;
      }
      long ms = 0;
      try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
         ms = findDuration(in, 0, in.length());
      } catch (Exception ignored) {
      }
      if (ms > 0) {
         DURATIONS.put(file.getPath(), ms);
      }
      return ms;
   }

   private static long findDuration(RandomAccessFile in, long from, long to) throws java.io.IOException {
      long pos = from;
      while (pos + 8 <= to) {
         in.seek(pos);
         long size = in.readInt() & 0xFFFFFFFFL;
         byte[] type = new byte[4];
         in.readFully(type);
         String name = new String(type, java.nio.charset.StandardCharsets.US_ASCII);
         long header = 8;
         if (size == 1) {
            size = in.readLong();
            header = 16;
         } else if (size == 0) {
            size = to - pos;
         }
         if (size < header) {
            return 0;
         }
         if (name.equals("moov")) {
            return findDuration(in, pos + header, pos + size);
         }
         if (name.equals("mvhd")) {
            int version = in.readUnsignedByte();
            in.skipBytes(3);
            long timescale;
            long duration;
            if (version == 1) {
               in.skipBytes(16);
               timescale = in.readInt() & 0xFFFFFFFFL;
               duration = in.readLong();
            } else {
               in.skipBytes(8);
               timescale = in.readInt() & 0xFFFFFFFFL;
               duration = in.readInt() & 0xFFFFFFFFL;
            }
            return timescale > 0 ? duration * 1000L / timescale : 0;
         }
         pos += size;
      }
      return 0;
   }

   public static String formatTime(long ms) {
      long s = Math.max(0, ms / 1000);
      return s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
   }

   public static String formatSize(long bytes) {
      if (bytes >= 1024L * 1024L * 1024L) {
         return String.format(Locale.ROOT, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
      }
      return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
   }

   // ---------------- REC indicator ----------------

   /** A small "REC" dot in the top-right corner while the replay is recording. */
   public static void renderIndicator(RenderScope scope, int screenWidth) {
      if (!ClipConfig.indicator.value || !ReplayBuffer.active()) {
         return;
      }
      boolean saving = ClipSaver.saving();
      String label = saving ? "SAVING" : "REC";
      float scale = 0.5F;
      int font = Theme.FONT.value;
      int textWidth = (int)(Fonts.getWidth(label, font) * scale);
      int width = 6 + 7 + 4 + textWidth + 6;
      int x = screenWidth - width - 4;
      int y = 4;
      scope.drawRoundedRectangle(x, y, width, 15, 4, 0x99000000);
      boolean blink = (System.currentTimeMillis() / 600L) % 2L == 0L;
      int dot = saving ? (blink ? 0xFFFFC53D : 0x66FFC53D) : 0xFFFF3B3B;
      scope.drawRoundedRectangle(x + 6, y + 4, 7, 7, 3, dot);
      scope.drawText(scale, label, x + 6 + 7 + 4, y + (15 - (int)(Fonts.getHeight() * scale)) / 2, font, 0xFFFFFFFF);
   }
}
