package org.vexclient.clips;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.vexclient.common.provider.Providers;

/**
 * Finds ffmpeg, the video encoder clips are made with. On Windows it's downloaded once from the
 * FFmpeg-Builds GitHub releases (the newest stable "gpl-shared" build), checked against the
 * release's SHA-256 list, and kept in .minecraft/vexclient/ffmpeg. Elsewhere, ffmpeg on the PATH
 * is used.
 */
public final class Ffmpeg {
   private static final String[] RELEASE_APIS = {
      "https://api.github.com/repos/FFmpeg-Builds/FFmpeg-Builds/releases/tags/latest",
      "https://api.github.com/repos/BtbN/FFmpeg-Builds/releases/tags/latest"
   };
   private static final Pattern STABLE = Pattern.compile("ffmpeg-n(\\d+)\\.(\\d+)-latest-win64-gpl-shared-[\\d.]+\\.zip");
   private static final String MASTER = "ffmpeg-master-latest-win64-gpl-shared.zip";

   public enum State { MISSING, DOWNLOADING, READY, FAILED }

   private static volatile State state = State.MISSING;
   private static volatile float progress;
   private static volatile String error = "";
   private static volatile File executable;
   /** What Auto found works, for H.264 and for H.265. */
   private static volatile String videoEncoder;
   private static volatile String autoHevc;

   private Ffmpeg() {
   }

   public static State state() {
      if (state == State.MISSING && find() != null) {
         state = State.READY;
      }
      return state;
   }

   public static float progress() {
      return progress;
   }

   public static String error() {
      return error;
   }

   public static boolean ready() {
      return state() == State.READY;
   }

   public static File executable() {
      return find();
   }

   public static File folder() {
      return new File(Providers.vex.getClient().getRunDirectory(), "vexclient/ffmpeg");
   }

   private static boolean windows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   private static File find() {
      if (executable != null && executable.isFile()) {
         return executable;
      }
      File local = new File(folder(), windows() ? "ffmpeg.exe" : "ffmpeg");
      if (local.isFile()) {
         return executable = local;
      }
      // Already installed and on the PATH?
      try {
         Process p = new ProcessBuilder(windows() ? "ffmpeg.exe" : "ffmpeg", "-hide_banner", "-version").redirectErrorStream(true).start();
         p.getInputStream().readAllBytes();
         if (p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0) {
            return executable = new File(windows() ? "ffmpeg.exe" : "ffmpeg");
         }
      } catch (Exception ignored) {
      }
      return null;
   }

   /** Starts downloading ffmpeg in the background, unless it's already there or on its way. */
   public static synchronized void ensure() {
      if (state() == State.READY || state == State.DOWNLOADING) {
         return;
      }
      if (!windows()) {
         state = State.FAILED;
         error = "Install ffmpeg and make sure it's on your PATH";
         return;
      }
      state = State.DOWNLOADING;
      progress = 0.0F;
      error = "";
      Thread thread = new Thread(() -> {
         try {
            download();
            state = State.READY;
            Providers.vex.logInfo("ffmpeg is ready for clipping");
         } catch (Exception e) {
            Providers.vex.logError("Couldn't download ffmpeg", e);
            error = e.getMessage() == null ? e.toString() : e.getMessage();
            state = State.FAILED;
         }
      }, "VexClient ffmpeg download");
      thread.setDaemon(true);
      thread.start();
   }

   private static void download() throws Exception {
      HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();
      JsonNode release = null;
      for (String api : RELEASE_APIS) {
         try {
            HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(api)).header("User-Agent", "VexClient").header("Accept", "application/vnd.github+json").build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
               release = new ObjectMapper().readTree(response.body());
               break;
            }
         } catch (IOException ignored) {
         }
      }
      if (release == null) {
         throw new IOException("Couldn't reach GitHub to download ffmpeg");
      }
      String zipName = null;
      String zipUrl = null;
      String sumsUrl = null;
      int best = -1;
      for (JsonNode asset : release.path("assets")) {
         String name = asset.path("name").asText();
         String url = asset.path("browser_download_url").asText();
         Matcher m = STABLE.matcher(name);
         if (m.matches()) {
            int version = Integer.parseInt(m.group(1)) * 1000 + Integer.parseInt(m.group(2));
            if (version > best) {
               best = version;
               zipName = name;
               zipUrl = url;
            }
         } else if (name.equals(MASTER) && best < 0 && zipName == null) {
            zipName = name;
            zipUrl = url;
         } else if (name.equals("checksums.sha256")) {
            sumsUrl = url;
         }
      }
      if (zipUrl == null) {
         throw new IOException("No Windows ffmpeg build in the latest release");
      }

      String expected = null;
      if (sumsUrl != null) {
         String sums = http.send(HttpRequest.newBuilder(URI.create(sumsUrl)).header("User-Agent", "VexClient").build(), HttpResponse.BodyHandlers.ofString()).body();
         for (String line : sums.split("\\R")) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length == 2 && parts[1].replace("*", "").equals(zipName)) {
               expected = parts[0].toLowerCase(Locale.ROOT);
            }
         }
      }

      File dir = folder();
      Files.createDirectories(dir.toPath());
      Path zip = dir.toPath().resolve("download.zip");
      HttpResponse<InputStream> response = http.send(HttpRequest.newBuilder(URI.create(zipUrl)).header("User-Agent", "VexClient").build(), HttpResponse.BodyHandlers.ofInputStream());
      if (response.statusCode() != 200) {
         throw new IOException("Download failed (HTTP " + response.statusCode() + ")");
      }
      long total = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(zip)) {
         byte[] buffer = new byte[1 << 16];
         long done = 0;
         int n;
         while ((n = in.read(buffer)) > 0) {
            out.write(buffer, 0, n);
            sha.update(buffer, 0, n);
            done += n;
            if (total > 0) {
               progress = (float)done / total * 0.95F;
            }
         }
      }
      String actual = HexFormat.of().formatHex(sha.digest());
      if (expected != null && !expected.equals(actual)) {
         Files.deleteIfExists(zip);
         throw new IOException("The ffmpeg download was damaged; try again");
      }

      // Only the programs and the libraries they need, from bin/.
      List<Path> extracted = new ArrayList<>();
      try (ZipInputStream in = new ZipInputStream(Files.newInputStream(zip))) {
         ZipEntry entry;
         while ((entry = in.getNextEntry()) != null) {
            String name = entry.getName();
            int slash = name.lastIndexOf('/');
            String file = name.substring(slash + 1);
            boolean wanted = name.contains("/bin/") && (file.equals("ffmpeg.exe") || file.endsWith(".dll"));
            if (!entry.isDirectory() && wanted) {
               Path target = dir.toPath().resolve(file);
               Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
               extracted.add(target);
            }
         }
      }
      Files.deleteIfExists(zip);
      if (extracted.stream().noneMatch((p) -> p.getFileName().toString().equals("ffmpeg.exe"))) {
         throw new IOException("ffmpeg.exe wasn't in the download");
      }
      executable = null;
      progress = 1.0F;
   }

   /** The video encoder to use: the chosen one, or the first that works for Auto. */
   public static synchronized String videoEncoder() {
      boolean hevc = ClipConfig.codec.value == 1;
      String[] gpu = hevc ? new String[]{"hevc_nvenc", "hevc_amf", "hevc_qsv"} : new String[]{"h264_nvenc", "h264_amf", "h264_qsv"};
      String cpu = hevc ? "libx265" : "libx264";
      String wanted = switch (ClipConfig.encoder.value) {
         case 1 -> gpu[0];
         case 2 -> gpu[1];
         case 3 -> gpu[2];
         case 4 -> cpu;
         default -> null;
      };
      if (wanted != null) {
         return wanted;
      }
      String cached = hevc ? autoHevc : videoEncoder;
      if (cached != null) {
         return cached;
      }
      String found = cpu;
      for (String candidate : gpu) {
         if (works(candidate)) {
            found = candidate;
            break;
         }
      }
      if (hevc) {
         autoHevc = found;
      } else {
         videoEncoder = found;
      }
      return found;
   }

   /** Whether this encoder actually runs here (it's in the build, and the hardware is there). */
   public static boolean works(String encoder) {
      try {
         Process p = command("-hide_banner", "-loglevel", "error", "-f", "lavfi", "-i", "color=black:s=256x256:r=30", "-frames:v", "5", "-c:v", encoder, "-f", "null", "-").redirectErrorStream(true).start();
         p.getInputStream().readAllBytes();
         return p.waitFor(15, TimeUnit.SECONDS) && p.exitValue() == 0;
      } catch (Exception e) {
         return false;
      }
   }

   /** Encoder settings for a bitrate, tuned for each encoder family. */
   public static List<String> encoderArgs(String encoder, int kbps, int fps) {
      List<String> args = new ArrayList<>(List.of("-c:v", encoder, "-b:v", kbps + "k", "-maxrate", (kbps * 3 / 2) + "k", "-bufsize", (kbps * 2) + "k", "-g", String.valueOf(fps)));
      // Graphics card encoders take the RGB picture as it is and convert it themselves, which
      // is much faster than converting on the CPU first.
      boolean takesRgb = encoder.endsWith("_nvenc") || encoder.endsWith("_amf");
      if (!takesRgb) {
         args.addAll(List.of("-pix_fmt", encoder.endsWith("_qsv") ? "nv12" : "yuv420p"));
      }
      if (encoder.endsWith("_nvenc")) {
         args.addAll(List.of("-preset", "p4", "-tune", "ll", "-rc", "vbr"));
      } else if (encoder.endsWith("_amf")) {
         args.addAll(List.of("-usage", "lowlatency", "-quality", "speed", "-rc", "vbr_peak"));
      } else if (encoder.endsWith("_qsv")) {
         args.addAll(List.of("-preset", "veryfast"));
      } else {
         // On the CPU, leave most of the cores to the game: a lighter preset and a cap on threads.
         int threads = Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors() / 3));
         args.addAll(List.of("-preset", "superfast", "-tune", "zerolatency", "-threads", String.valueOf(threads)));
      }
      if (encoder.startsWith("hevc") || encoder.equals("libx265")) {
         args.addAll(List.of("-tag:v", "hvc1"));
      }
      return args;
   }

   public static ProcessBuilder command(String... args) {
      return command(List.of(args));
   }

   public static ProcessBuilder command(List<String> args) {
      List<String> full = new ArrayList<>();
      File exe = find();
      full.add(exe == null ? "ffmpeg" : exe.getPath());
      full.addAll(args);
      ProcessBuilder builder = new ProcessBuilder(full);
      if (exe != null && exe.getParentFile() != null) {
         builder.directory(exe.getParentFile());
      }
      return builder;
   }

   /** Runs ffmpeg to completion; throws with its last error lines if it fails. */
   public static void run(List<String> args, long timeoutSeconds) throws IOException, InterruptedException {
      Process p = command(args).redirectErrorStream(true).start();
      List<String> tail = new ArrayList<>();
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
         String line;
         while ((line = reader.readLine()) != null) {
            tail.add(line);
            if (tail.size() > 8) {
               tail.remove(0);
            }
         }
      }
      if (!p.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
         p.destroyForcibly();
         throw new IOException("ffmpeg took too long");
      }
      if (p.exitValue() != 0) {
         throw new IOException("ffmpeg failed: " + String.join(" | ", tail));
      }
   }
}
