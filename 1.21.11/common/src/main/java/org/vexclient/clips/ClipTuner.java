package org.vexclient.clips;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.ConfigManager;

/**
 * "Find best settings": tests this PC and picks clip settings it can record smoothly. It checks
 * which graphics card encoders work, times how fast each resolution encodes (fed raw frames the
 * way the game sends them), looks at the game's own frame rate, and keeps a safety margin since
 * the game is running at the same time.
 */
public final class ClipTuner {
   /** How much faster than real time encoding must be, to leave room for the game itself. */
   private static final double HEADROOM = 1.7;
   private static final Pattern SPEED = Pattern.compile("speed=\\s*([\\d.]+)x");
   private static volatile boolean running;
   private static volatile String status = "";
   private static volatile float progress;

   private ClipTuner() {
   }

   public static boolean running() {
      return running;
   }

   public static String status() {
      return status;
   }

   public static float progress() {
      return progress;
   }

   public static void start() {
      if (running) {
         return;
      }
      running = true;
      progress = 0.0F;
      status = "Getting ready...";
      Thread thread = new Thread(() -> {
         try {
            tune();
         } catch (Exception e) {
            Providers.vex.logError("Finding clip settings failed", e);
            status = "Couldn't finish testing: " + (e.getMessage() == null ? e.toString() : e.getMessage());
         } finally {
            running = false;
            progress = 1.0F;
         }
      }, "VexClient clip settings test");
      thread.setDaemon(true);
      thread.start();
   }

   private static void tune() throws Exception {
      // The replay pauses while testing (see ReplayBuffer.update), so it doesn't skew the results.
      ReplayBuffer.stop();
      Ffmpeg.ensure();
      while (Ffmpeg.state() == Ffmpeg.State.DOWNLOADING) {
         status = "Downloading the video encoder (one time)... " + (int)(Ffmpeg.progress() * 100) + "%";
         Thread.sleep(250L);
      }
      if (!Ffmpeg.ready()) {
         status = "Can't test: " + Ffmpeg.error();
         return;
      }

      int width = ReplayBuffer.windowWidth();
      int height = ReplayBuffer.windowHeight();
      if (width <= 0 || height <= 0) {
         width = 1920;
         height = 1080;
      }

      status = "Checking your graphics card...";
      progress = 0.05F;
      String encoder = "libx264";
      int encoderChoice = 4;
      String[][] gpu = {{"h264_nvenc", "1"}, {"h264_amf", "2"}, {"h264_qsv", "3"}};
      for (String[] candidate : gpu) {
         if (Ffmpeg.works(candidate[0])) {
            encoder = candidate[0];
            encoderChoice = Integer.parseInt(candidate[1]);
            break;
         }
      }
      boolean hardware = encoderChoice != 4;

      // Your frame rate while playing; menus (like this one) can run much slower or faster.
      progress = 0.12F;
      int gameFps = Clips.gameplayFps();
      if (gameFps <= 0) {
         status = "Measuring the game's frame rate...";
         gameFps = sampleGameFps();
      }

      // Resolutions to try, best first, never above the game window.
      Map<Integer, Integer> heights = new LinkedHashMap<>();
      heights.put(0, height);
      for (int[] option : new int[][]{{1, 1440}, {2, 1080}, {3, 720}, {4, 480}}) {
         if (option[1] < height) {
            heights.put(option[0], option[1]);
         }
      }
      Map<Integer, Double> speed = new LinkedHashMap<>();
      int done = 0;
      File frame = makeFrame(width, height);
      try {
         for (Map.Entry<Integer, Integer> h : heights.entrySet()) {
            int outH = h.getValue() & ~1;
            int outW = (int)Math.round((double)width * outH / height) & ~1;
            status = "Testing " + label(h.getKey(), height) + "...";
            progress = 0.2F + 0.75F * done / heights.size();
            double s = benchmark(frame, width, height, outW, outH, encoder);
            speed.put(h.getKey(), s);
            Providers.vex.logInfo("Clip settings test: " + label(h.getKey(), height) + " with " + encoder + " encodes at " + String.format(java.util.Locale.ROOT, "%.2f", s) + "x real time");
            ++done;
            if (s >= HEADROOM * 2) {
               // Comfortable at this size; smaller ones will be too.
               break;
            }
         }
      } finally {
         frame.delete();
      }

      // Smoothest picture the PC can keep up with: 60 fps when the game itself runs well above it.
      boolean sixty = gameFps >= 70;
      int resolution = -1;
      int fpsChoice = 1;
      List<int[]> plan = new ArrayList<>();
      // 60 fps only at 720p or more; past that, a sharper 30 fps looks better.
      for (Map.Entry<Integer, Integer> h : heights.entrySet()) {
         if (sixty && h.getValue() >= 720) {
            plan.add(new int[]{h.getKey(), 60});
         }
      }
      for (int key : heights.keySet()) {
         plan.add(new int[]{key, 30});
      }
      for (int[] option : plan) {
         Double s = speed.get(option[0]);
         if (s != null && s * 60.0 / option[1] >= HEADROOM) {
            resolution = option[0];
            fpsChoice = option[1] == 60 ? 2 : 1;
            break;
         }
      }
      if (resolution < 0) {
         // Even the smallest tested size is tight: go small and steady.
         resolution = heights.containsKey(4) ? 4 : heights.keySet().stream().reduce((a, b) -> b).orElse(0);
         fpsChoice = 1;
      }

      ClipConfig.encoder.value = encoderChoice;
      ClipConfig.codec.value = 0;
      ClipConfig.resolution.value = resolution;
      ClipConfig.fps.value = fpsChoice;
      ClipConfig.quality.value = hardware ? 2 : 1;
      ConfigManager.save();
      status = "Set to " + label(resolution, height) + " · " + ClipConfig.fps() + " fps · " + ClipConfig.quality.getSelection() + " quality · " + ClipConfig.encoder.getSelection() + (gameFps > 0 ? "  (game running at " + gameFps + " fps)" : "");
   }

   private static String label(int resolution, int nativeHeight) {
      return switch (resolution) {
         case 1 -> "1440p";
         case 2 -> "1080p";
         case 3 -> "720p";
         case 4 -> "480p";
         default -> "Native (" + nativeHeight + "p)";
      };
   }

   /** The game's average frame rate over about two seconds. */
   private static int sampleGameFps() throws InterruptedException {
      int total = 0;
      int samples = 0;
      for (int i = 0; i < 8; ++i) {
         Thread.sleep(250L);
         int fps = Minecraft.getInstance().getFps();
         if (fps > 0) {
            total += fps;
            ++samples;
         }
      }
      return samples == 0 ? 0 : total / samples;
   }

   /** One raw RGBA frame with some detail in it, like a game frame. */
   private static File makeFrame(int width, int height) throws Exception {
      File file = File.createTempFile("vexclient-clip-test", ".raw");
      file.deleteOnExit();
      byte[] row = new byte[width * 4];
      try (OutputStream out = new java.io.BufferedOutputStream(Files.newOutputStream(file.toPath()), 1 << 20)) {
         java.util.Random random = new java.util.Random(7);
         for (int y = 0; y < height; ++y) {
            for (int x = 0; x < width; ++x) {
               int i = x * 4;
               int noise = random.nextInt(48);
               row[i] = (byte)((x * 255 / width + noise) & 0xFF);
               row[i + 1] = (byte)((y * 255 / height + noise) & 0xFF);
               row[i + 2] = (byte)((x + y + noise) & 0xFF);
               row[i + 3] = (byte)0xFF;
            }
            out.write(row);
         }
      }
      return file;
   }

   /** How many times faster than real time this size encodes at 60 fps, the way the replay does it. */
   private static double benchmark(File frame, int width, int height, int outW, int outH, String encoder) throws Exception {
      List<String> args = new ArrayList<>(List.of("-hide_banner", "-nostats", "-stats", "-stream_loop", "179", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", width + "x" + height, "-r", "60", "-i", frame.getPath()));
      String filter = "vflip";
      if (outW != width || outH != height) {
         filter += ",scale=" + outW + ":" + outH + ":flags=bicubic";
      }
      args.addAll(List.of("-vf", filter));
      args.addAll(Ffmpeg.encoderArgs(encoder, ClipConfig.bitrateKbps(outW, outH), 60));
      args.addAll(List.of("-f", "null", "-"));
      Process p = Ffmpeg.command(args).redirectErrorStream(true).start();
      double speed = 0.0;
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
         String line;
         while ((line = reader.readLine()) != null) {
            for (String part : line.split("\r")) {
               Matcher m = SPEED.matcher(part);
               if (m.find()) {
                  speed = Double.parseDouble(m.group(1));
               }
            }
         }
      }
      if (!p.waitFor(60, TimeUnit.SECONDS)) {
         p.destroyForcibly();
      }
      return speed;
   }
}
