package org.vexclient.impl.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.vexclient.common.provider.Providers;

/**
 * The hats, wings and pets from cosmetics/meshes.json: smooth meshes in skin pixels, y up, front is -z,
 * made by tools/cosmetics/build.js. The jar has a copy; newer ones are downloaded from the website
 * (CosmeticAssets) and swapped in while playing. The store's previews are drawn from the same file.
 */
public final class CosmeticModels {
   /** The newest file layout this client understands. */
   public static final int FORMAT = 1;
   private static volatile Loaded current;

   /** A whole set of models and when it was built (milliseconds since 1970), to tell newer sets apart. */
   public record Loaded(Map<String, Model> models, long built) {
   }

   private CosmeticModels() {
   }

   /** One moving piece of a model (a wing, a leg, a head) and its triangles. */
   public static final class Part {
      public final String anim;
      public final float px, py, pz;
      public final float phase;
      /** Fixed turn about the pivot (radians, about x, then y, then z). */
      public final float rx, ry, rz;
      /** How fast and how big the newer movements are (1 is normal). */
      public final float speed, amount;
      /** Drawn a second time on the other side, x flipped (wings, legs). */
      public final boolean mirror;
      /** Coloured with the player's choice (or the model's tint): its colours are greys. */
      public final boolean tint;
      /** The part this one moves with (a forearm with its upper arm), or null. */
      public Part parent;
      /** Per point: position (3), normal (3), texture position in the sheet, 0 to 1 (2), colour (ARGB). */
      public final float[] pos;
      public final float[] nrm;
      public final float[] uv;
      public final int[] argb;
      /** Three points per triangle. */
      public final int[] triangles;

      Part(String anim, float px, float py, float pz, float phase, float rx, float ry, float rz, float speed, float amount, boolean mirror, boolean tint, float[] pos, float[] nrm, float[] uv, int[] argb, int[] triangles) {
         this.anim = anim;
         this.px = px;
         this.py = py;
         this.pz = pz;
         this.phase = phase;
         this.rx = rx;
         this.ry = ry;
         this.rz = rz;
         this.speed = speed;
         this.amount = amount;
         this.mirror = mirror;
         this.tint = tint;
         this.pos = pos;
         this.nrm = nrm;
         this.uv = uv;
         this.argb = argb;
         this.triangles = triangles;
      }

      public int points() {
         return this.argb.length;
      }
   }

   public static final class Model {
      public final String id;
      public final String kind;
      public final String gait;
      public final List<Part> parts;
      /** The middle of the model and how far it reaches from it (skin pixels), for framing previews. */
      public final float centerX, centerY, centerZ, radius;
      /** The highest point (skin pixels, y up). */
      public final float topY;
      /** The colour (RGB) its tinted parts have unless the player picks one; -1 if it has none. */
      public final int tint;

      Model(String id, String kind, String gait, int tint, List<Part> parts) {
         this.id = id;
         this.tint = tint;
         this.kind = kind;
         this.gait = gait;
         this.parts = parts;
         float x1 = Float.MAX_VALUE, y1 = Float.MAX_VALUE, z1 = Float.MAX_VALUE, x2 = -Float.MAX_VALUE, y2 = -Float.MAX_VALUE, z2 = -Float.MAX_VALUE;
         boolean any = false;
         for (Part p : parts) {
            for (int i = 0; i < p.points(); ++i) {
               float x = p.pos[i * 3], y = p.pos[i * 3 + 1], z = p.pos[i * 3 + 2];
               any = true;
               x1 = Math.min(x1, p.mirror ? Math.min(x, -x) : x);
               x2 = Math.max(x2, p.mirror ? Math.max(x, -x) : x);
               y1 = Math.min(y1, y);
               y2 = Math.max(y2, y);
               z1 = Math.min(z1, z);
               z2 = Math.max(z2, z);
            }
         }
         this.centerX = any ? (x1 + x2) / 2.0F : 0.0F;
         this.centerY = any ? (y1 + y2) / 2.0F : 0.0F;
         this.centerZ = any ? (z1 + z2) / 2.0F : 0.0F;
         this.radius = any ? (float)Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1)) / 2.0F : 1.0F;
         this.topY = any ? y2 : 0.0F;
      }
   }

   /**
    * The model for a cosmetic id, or null if there's none. The id may carry the colour the player picked
    * ("hat_hair_bow#ff4fa0", as the server sends it); see colourOf.
    */
   public static Model get(String id) {
      if (id == null) {
         return null;
      }
      int hash = id.indexOf('#');
      return all().get(hash < 0 ? id : id.substring(0, hash));
   }

   /** The colour picked in an id like "hat_hair_bow#ff4fa0" (RGB), or -1 if it has none. */
   public static int colourOf(String id) {
      int hash = id == null ? -1 : id.indexOf('#');
      if (hash < 0 || id.length() != hash + 7) {
         return -1;
      }
      try {
         return Integer.parseInt(id.substring(hash + 1), 16);
      } catch (NumberFormatException e) {
         return -1;
      }
   }

   /** An id wearing a colour (RGB; -1 for the model's own). */
   public static String withColour(String id, int rgb) {
      if (id == null || id.isEmpty()) {
         return id;
      }
      int hash = id.indexOf('#');
      String base = hash < 0 ? id : id.substring(0, hash);
      return rgb < 0 ? base : base + "#" + String.format("%06x", rgb & 0xFFFFFF);
   }

   public static Map<String, Model> all() {
      Loaded l = current;
      if (l == null) {
         synchronized (CosmeticModels.class) {
            if (current == null) {
               current = bundled();
            }
            l = current;
         }
      }
      return l.models();
   }

   /** When the models in use were built; 0 if unknown. */
   public static long built() {
      all();
      return current.built();
   }

   /** Uses a newer set of models from now on. */
   public static void replace(Loaded loaded) {
      current = loaded;
   }

   /** The copy in the jar. */
   private static Loaded bundled() {
      try (InputStream in = CosmeticModels.class.getResourceAsStream("/assets/vexclient/cosmetics/meshes.json")) {
         if (in != null) {
            return parse(in);
         }
      } catch (Exception e) {
         Providers.vex.logError("Couldn't load cosmetic models", e);
      }
      return new Loaded(Map.of(), 0L);
   }

   private static ByteBuffer bytes(JsonObject p, String key) {
      return ByteBuffer.wrap(Base64.getDecoder().decode(p.get(key).getAsString())).order(ByteOrder.LITTLE_ENDIAN);
   }

   /** Reads a meshes.json; throws if it is broken or newer than this client understands. */
   public static Loaded parse(InputStream in) throws Exception {
      Map<String, Model> out = new HashMap<>();
      {
         JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
         int format = root.has("format") ? root.get("format").getAsInt() : 1;
         if (format > FORMAT) {
            throw new IllegalStateException("cosmetics format " + format + " needs a newer VexClient");
         }
         long built = root.has("built") ? root.get("built").getAsLong() : 0L;
         float sheet = root.get("sheet").getAsFloat();
         for (JsonElement e : root.getAsJsonArray("items")) {
            JsonObject item = e.getAsJsonObject();
            String id = item.get("id").getAsString();
            String kind = item.get("kind").getAsString();
            String gait = item.has("gait") ? item.get("gait").getAsString() : "none";
            int tint = -1;
            if (item.has("tint")) {
               String hex = item.get("tint").getAsString();
               if (hex.matches("#[0-9a-fA-F]{6}")) {
                  tint = Integer.parseInt(hex.substring(1), 16);
               }
            }
            List<Part> parts = new ArrayList<>();
            for (JsonElement pe : item.getAsJsonArray("parts")) {
               JsonObject p = pe.getAsJsonObject();
               JsonArray pivot = p.has("pivot") ? p.getAsJsonArray("pivot") : null;
               JsonArray rot = p.has("rot") ? p.getAsJsonArray("rot") : null;
               float d = (float)Math.PI / 180.0F;
               ByteBuffer pb = bytes(p, "pos"), nb = bytes(p, "nrm"), ub = bytes(p, "uv"), cb = bytes(p, "col"), ib = bytes(p, "idx");
               int n = pb.remaining() / 6;
               float[] pos = new float[n * 3], nrm = new float[n * 3], uv = new float[n * 2];
               int[] argb = new int[n];
               for (int i = 0; i < n * 3; ++i) {
                  pos[i] = pb.getShort() / 100.0F;
                  nrm[i] = nb.get() / 127.0F;
               }
               for (int i = 0; i < n * 2; ++i) {
                  uv[i] = (ub.getShort() & 0xFFFF) / 8.0F / sheet;
               }
               for (int i = 0; i < n; ++i) {
                  argb[i] = 0xFF000000 | (cb.get() & 255) << 16 | (cb.get() & 255) << 8 | (cb.get() & 255);
               }
               int[] triangles = new int[ib.remaining() / 2];
               for (int i = 0; i < triangles.length; ++i) {
                  triangles[i] = ib.getShort() & 0xFFFF;
                  if (triangles[i] >= n) {
                     throw new IllegalStateException(id + ": a triangle points past the last point");
                  }
               }
               if (nb.capacity() != n * 3 || ub.capacity() != n * 4 || cb.capacity() != n * 3 || triangles.length % 3 != 0) {
                  throw new IllegalStateException(id + ": the mesh's parts don't match in size");
               }
               Part part = new Part(
                  p.has("anim") ? p.get("anim").getAsString() : "none",
                  pivot != null ? pivot.get(0).getAsFloat() : 0.0F,
                  pivot != null ? pivot.get(1).getAsFloat() : 0.0F,
                  pivot != null ? pivot.get(2).getAsFloat() : 0.0F,
                  p.has("phase") ? p.get("phase").getAsFloat() : 0.0F,
                  rot != null ? rot.get(0).getAsFloat() * d : 0.0F,
                  rot != null ? rot.get(1).getAsFloat() * d : 0.0F,
                  rot != null ? rot.get(2).getAsFloat() * d : 0.0F,
                  p.has("speed") ? p.get("speed").getAsFloat() : 1.0F,
                  p.has("amount") ? p.get("amount").getAsFloat() : 1.0F,
                  p.has("mirror") && p.get("mirror").getAsBoolean(),
                  p.has("tint") && p.get("tint").getAsBoolean(),
                  pos, nrm, uv, argb, triangles);
               if (p.has("parent")) {
                  int index = p.get("parent").getAsInt();
                  // Only an earlier part can be a parent, so there are no loops.
                  part.parent = index >= 0 && index < parts.size() ? parts.get(index) : null;
               }
               parts.add(part);
            }
            out.put(id, new Model(id, kind, gait, tint, Collections.unmodifiableList(parts)));
         }
         return new Loaded(Collections.unmodifiableMap(out), built);
      }
   }
}
