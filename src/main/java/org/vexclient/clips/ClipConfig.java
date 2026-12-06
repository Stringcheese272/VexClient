package org.vexclient.clips;

import org.vexclient.config.ConfigManager;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;

/** Settings for clipping, shown on the Clips page. */
public final class ClipConfig {
   public static ConfigManager config;

   public static final BoolProperty recording = Property.bool(false);
   public static final KeybindingProperty saveKey = Property.keybinding(297);
   public static final KeybindingProperty toggleKey = Property.keybinding(298);
   public static final IntProperty length = Property.integer(30).range(10, 300, 5).unit("s");

   public static final SelectProperty resolution = Property.select(2, "Native", "1440p", "1080p", "720p", "480p");
   public static final SelectProperty fps = Property.select(2, "24", "30", "60", "120");
   public static final SelectProperty quality = Property.select(2, "Low", "Medium", "High", "Ultra");
   public static final SelectProperty encoder = Property.select(0, "Auto", "NVIDIA (NVENC)", "AMD (AMF)", "Intel (Quick Sync)", "CPU (x264)");
   public static final SelectProperty codec = Property.select(0, "H.264", "H.265 (HEVC)");

   public static final SelectProperty audio = Property.select(0, "Game only", "All desktop audio", "None");
   public static final IntProperty gameVolume = Property.integer(100).range(0, 200, 5).unit("%");
   public static final BoolProperty microphone = Property.bool(false);
   public static final IntProperty micVolume = Property.integer(100).range(0, 200, 5).unit("%");
   /** Minecraft's sound reaches the speakers a little after the picture; this lines them up. */
   public static final IntProperty audioSync = Property.integer(80).range(-200, 300, 10).unit(" ms");

   public static final BoolProperty indicator = Property.bool(true);
   public static final BoolProperty savedSound = Property.bool(true);
   public static final BoolProperty savedToast = Property.bool(true);
   public static final IntProperty storageLimit = Property.integer(0).range(0, 100, 1).unit(" GB");

   private ClipConfig() {
   }

   public static void init(ConfigManager parent) {
      config = parent.sub("Clipping");
      ConfigManager c = config;
      c.property("Instant replay", recording, "Keep recording the last few minutes in the background so you can save a clip at any time");
      c.property("Save clip key", saveKey, "Save the last part of what you played as a clip");
      c.property("Replay on/off key", toggleKey, "Turn the background recording on or off");
      c.property("Clip length", length, "How much of the recent gameplay a clip keeps");
      ConfigManager video = c.sub("Video");
      video.property("Resolution", resolution, "Native records at your window's size; the others scale it down");
      video.property("Frame rate", fps, "Frames per second the clips are recorded at");
      video.property("Quality", quality, "Higher quality means bigger files");
      video.property("Encoder", encoder, "Auto picks your graphics card's encoder, or the CPU if there isn't one");
      video.property("Format", codec, "H.264 plays everywhere; H.265 makes smaller files at the same quality");
      ConfigManager sound = c.sub("Audio");
      sound.property("Record", audio, "Game only leaves out Discord, music and anything else playing");
      sound.property("Game volume", gameVolume, "How loud the game is in clips");
      sound.property("Microphone", microphone, "Also record your default microphone");
      sound.property("Microphone volume", micVolume, "How loud your microphone is in clips");
      sound.property("Audio sync", audioSync, "Moves the sound earlier by this much; raise it if sounds come late in clips, lower it if they come early");
      ConfigManager extras = c.sub("Extras");
      extras.property("Recording indicator", indicator, "Show a small REC dot in the corner while the replay is recording");
      extras.property("Saved sound", savedSound, "Play a sound when a clip is saved");
      extras.property("Saved notification", savedToast, "Show a notification when a clip is saved");
      extras.property("Storage limit", storageLimit, "Delete the oldest clips when the folder gets bigger than this; 0 keeps everything");
   }

   public static int fps() {
      return switch (fps.value) {
         case 0 -> 24;
         case 1 -> 30;
         case 3 -> 120;
         default -> 60;
      };
   }

   /** Output height, or 0 for the window's own size. */
   public static int targetHeight() {
      return switch (resolution.value) {
         case 1 -> 1440;
         case 2 -> 1080;
         case 3 -> 720;
         case 4 -> 480;
         default -> 0;
      };
   }

   /** Bitrate in kbit/s for a picture this size, at the chosen quality and frame rate. */
   public static int bitrateKbps(int width, int height) {
      double bitsPerPixel = switch (quality.value) {
         case 0 -> 0.05;
         case 1 -> 0.08;
         case 3 -> 0.2;
         default -> 0.12;
      };
      if (codec.value == 1) {
         bitsPerPixel *= 0.65;
      }
      double kbps = (double)width * height * Math.min(fps(), 60) * bitsPerPixel / 1000.0;
      return (int)Math.max(1500, Math.min(150000, kbps));
   }
}
