package org.vexclient.impl.cosmetics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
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
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.ui.screens.CosmeticsScreen;

/**
 * Keeps cosmetics up to date from the website, so new hats, wings and pets need no new jar. The client
 * reads cosmetics/manifest.json; when it lists a newer build than the one in use, it downloads
 * meshes.json and materials.png, checks each against the SHA-256 in the manifest, keeps them in
 * .minecraft/vexclient/cosmetics and swaps them in while playing. The copies in the jar are used until
 * then and whenever the website can't be reached. Only data is downloaded, never code.
 *
 * It checks when the game starts, each time it connects to the VexClient server, and when the server
 * says the cosmetics changed.
 */
public final class CosmeticAssets {
   private static final String BASE = System.getProperty("vexclient.cosmeticsUrl", "https://vexclient.dev/cosmetics/");
   private static final int MAX_MANIFEST = 64 * 1024;
   private static final int MAX_MESHES = 32 * 1024 * 1024;
   private static final int MAX_TEXTURE = 8 * 1024 * 1024;
   private static final int MAX_SHEET = 4096;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).followRedirects(HttpClient.Redirect.NEVER).build();
   private static final IdentifierRef LIVE_TEXTURE = IdentifierRef.ofVex("cosmetics/live_materials");
   private static final AtomicBoolean BUSY = new AtomicBoolean();
   /** The newest build swapped in or on its way (the swap itself waits for the render thread). */
   private static volatile long newest;

   private CosmeticAssets() {
   }

   /** At start-up: use what was downloaded last time (if newer than the jar's), then look for newer. */
   public static void start() {
      run(0L, true);
   }

   /** The server says the cosmetics changed (or we just connected): look, after a moment, so not everyone downloads at once. */
   public static void changed() {
      run(ThreadLocalRandom.current().nextLong(1000L, 15000L), false);
   }

   private static void run(long delay, boolean cached) {
      Thread t = new Thread(() -> {
         if (!BUSY.compareAndSet(false, true)) {
            return;
         }
         try {
            if (delay > 0L) {
               Thread.sleep(delay);
            }
            if (cached) {
               useCached();
            }
            // Offline accounts never download from the VexClient website.
            if (!org.vexclient.client.OfflineMode.isEnabled()) {
               check();
            }
         } catch (InterruptedException ignored) {
         } catch (Exception e) {
            Providers.vex.logError("Couldn't update cosmetics: " + e.getMessage());
         } finally {
            BUSY.set(false);
         }
      }, "VexClient cosmetics");
      t.setDaemon(true);
      t.start();
   }

   private static Path folder() {
      return FabricLoader.getInstance().getGameDir().resolve("vexclient").resolve("cosmetics");
   }

   /** The files saved last time, if they are whole and newer than the jar's. */
   private static void useCached() {
      try {
         Path dir = folder();
         Path manifestFile = dir.resolve("manifest.json");
         if (!Files.isRegularFile(manifestFile)) {
            return;
         }
         JsonObject manifest = JsonParser.parseString(Files.readString(manifestFile, StandardCharsets.UTF_8)).getAsJsonObject();
         if (built(manifest) <= newest()) {
            return;
         }
         byte[] meshes = Files.readAllBytes(dir.resolve("meshes.json"));
         byte[] texture = Files.readAllBytes(dir.resolve("materials.png"));
         if (!matches(meshes, manifest, "meshes") || !matches(texture, manifest, "materials")) {
            return;
         }
         apply(meshes, texture);
      } catch (Exception e) {
         Providers.vex.logError("Couldn't use the saved cosmetics: " + e.getMessage());
      }
   }

   private static void check() throws Exception {
      byte[] manifestBytes = get("manifest.json", MAX_MANIFEST);
      if (manifestBytes == null) {
         return;
      }
      JsonObject manifest = JsonParser.parseString(new String(manifestBytes, StandardCharsets.UTF_8)).getAsJsonObject();
      int format = manifest.has("format") ? manifest.get("format").getAsInt() : 1;
      if (format > CosmeticModels.FORMAT || built(manifest) <= newest()) {
         return;
      }
      byte[] meshes = get("meshes.json?b=" + built(manifest), MAX_MESHES);
      byte[] texture = get("materials.png?b=" + built(manifest), MAX_TEXTURE);
      if (meshes == null || texture == null) {
         return;
      }
      if (!matches(meshes, manifest, "meshes") || !matches(texture, manifest, "materials")) {
         throw new IllegalStateException("the downloaded files don't match the manifest");
      }
      apply(meshes, texture);
      // Saved after they've loaded fine; the manifest last, so a half-saved set is never used.
      Path dir = folder();
      Files.createDirectories(dir);
      save(dir.resolve("meshes.json"), meshes);
      save(dir.resolve("materials.png"), texture);
      save(dir.resolve("manifest.json"), manifestBytes);
   }

   /** Reads both files, then swaps them in on the render thread. Throws if either is broken. */
   private static void apply(byte[] meshes, byte[] texture) throws Exception {
      CosmeticModels.Loaded loaded;
      try (InputStream in = new ByteArrayInputStream(meshes)) {
         loaded = CosmeticModels.parse(in);
      }
      if (loaded.built() <= newest()) {
         return;
      }
      BufferedImage image = ImageIO.read(new ByteArrayInputStream(texture));
      if (image == null || image.getWidth() > MAX_SHEET || image.getHeight() > MAX_SHEET) {
         throw new IllegalStateException("the materials texture isn't a usable PNG");
      }
      newest = loaded.built();
      Minecraft.getInstance().execute(() -> {
         Providers.vex.registerBufferedImageTexture(LIVE_TEXTURE, image);
         CosmeticRenderer.useTexture((Identifier)(Object)LIVE_TEXTURE);
         CosmeticModels.replace(loaded);
         CosmeticsScreen.cosmeticsChanged();
         org.vexclient.core.VexClient.LOGGER.info("Cosmetics updated ({} models)", loaded.models().size());
      });
   }

   /** A file from the website, or null if it isn't there. Stops reading past max bytes. */
   private static byte[] get(String name, int max) throws Exception {
      HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + name)).timeout(Duration.ofSeconds(30L)).header("User-Agent", "VexClient").GET().build();
      HttpResponse<InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
      try (InputStream in = response.body()) {
         if (response.statusCode() != 200) {
            return null;
         }
         byte[] bytes = in.readNBytes(max + 1);
         if (bytes.length > max) {
            throw new IllegalStateException(name + " is too big");
         }
         return bytes;
      }
   }

   private static long newest() {
      return Math.max(newest, CosmeticModels.built());
   }

   private static long built(JsonObject manifest) {
      return manifest.has("built") ? manifest.get("built").getAsLong() : 0L;
   }

   /** Whether a file has the size and SHA-256 the manifest gives for it. */
   private static boolean matches(byte[] bytes, JsonObject manifest, String key) throws Exception {
      if (!manifest.has(key)) {
         return false;
      }
      JsonObject entry = manifest.getAsJsonObject(key);
      String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
      return entry.get("size").getAsLong() == bytes.length && sha.equalsIgnoreCase(entry.get("sha256").getAsString());
   }

   private static void save(Path file, byte[] bytes) throws Exception {
      Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.write(tmp, bytes);
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }
}
