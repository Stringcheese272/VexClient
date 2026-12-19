package org.vexclient.impl.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws a cosmetic model, animated: smooth triangles tinted by their colour and textured with their
 * material (felt, leather, feathers...) from textures/cosmetics/materials.png. The animation rules match
 * the store's previews (cosmetics/preview.js on the website): keep the two in step.
 */
public final class CosmeticRenderer {
   private static final Identifier MATERIALS = Identifier.fromNamespaceAndPath("vexclient", "textures/cosmetics/materials.png");
   private static final float PI = (float)Math.PI;
   private static volatile RenderType type;
   /** The materials texture: the jar's, until a newer one is downloaded (CosmeticAssets). */
   private static volatile Identifier texture = MATERIALS;
   /** Points moved into place for the part being drawn (reused: drawing happens on one thread). */
   private static float[] placed = new float[0];
   private static float[] turned = new float[0];
   private static int[] tinted = new int[0];

   private CosmeticRenderer() {
   }

   /** Textured, both sides drawn (thin parts like wings are seen from both sides). */
   public static RenderType renderType() {
      RenderType t = type;
      if (t == null) {
         t = type = RenderTypes.entityCutoutNoCull(texture);
      }
      return t;
   }

   /** Draws with a downloaded materials texture from now on. */
   public static void useTexture(Identifier id) {
      texture = id;
      type = null;
   }

   /**
    * Where the model goes in the parent's space, in skin pixels: model y is up, Minecraft's model space
    * has y down. scale 0.5 makes it half size (pets are mini).
    */
   public record Placement(float x, float y, float z, float scale) {
   }

   /** What moves the model: seconds, distance walked, walking speed (0 standing, 1 running). */
   public record Motion(float t, float walkPos, float walkSpeed) {
   }

   private static final class Gait {
      float y;
      float roll;
      float squish;
   }

   public static void draw(CosmeticModels.Model model, Motion motion, Placement at, PoseStack.Pose pose, VertexConsumer out, int light) {
      draw(model, motion, at, pose, out, light, -1);
   }

   /** colour: what the player picked for the tinted parts (RGB), or -1 for the model's own tint. */
   public static void draw(CosmeticModels.Model model, Motion motion, Placement at, PoseStack.Pose pose, VertexConsumer out, int light, int colour) {
      int tint = colour >= 0 ? colour : model.tint;
      boolean pet = "pet".equals(model.kind);
      Gait g = pet ? gait(model.gait, motion) : new Gait();
      Matrix4f local = new Matrix4f();
      Matrix4f full = new Matrix4f();
      Matrix3f normals = new Matrix3f();
      Vector3f v = new Vector3f();
      for (CosmeticModels.Part part : model.parts) {
         int n = part.points();
         if (placed.length < n * 3) {
            placed = new float[n * 3];
            turned = new float[n * 3];
         }
         int[] colours = part.argb;
         if (part.tint && tint >= 0) {
            if (tinted.length < n) {
               tinted = new int[n];
            }
            for (int i = 0; i < n; ++i) {
               tinted[i] = tinted(part.argb[i], tint);
            }
            colours = tinted;
         }
         for (int side = 1; side >= -1; side -= 2) {
            if (side < 0 && !part.mirror) {
               break;
            }
            // Animation only turns, moves and stretches a part, so where four points go says where all go.
            float[] o = place(0.0F, 0.0F, 0.0F, part, side, g, motion, at);
            float[] x = place(1.0F, 0.0F, 0.0F, part, side, g, motion, at);
            float[] y = place(0.0F, 1.0F, 0.0F, part, side, g, motion, at);
            float[] z = place(0.0F, 0.0F, 1.0F, part, side, g, motion, at);
            local.set(
               x[0] - o[0], x[1] - o[1], x[2] - o[2], 0.0F,
               y[0] - o[0], y[1] - o[1], y[2] - o[2], 0.0F,
               z[0] - o[0], z[1] - o[1], z[2] - o[2], 0.0F,
               o[0], o[1], o[2], 1.0F);
            full.set(pose.pose()).mul(local);
            normals.set(local);
            normals.set(new Matrix3f(pose.normal()).mul(normals));
            for (int i = 0; i < n; ++i) {
               full.transformPosition(part.pos[i * 3], part.pos[i * 3 + 1], part.pos[i * 3 + 2], v);
               placed[i * 3] = v.x;
               placed[i * 3 + 1] = v.y;
               placed[i * 3 + 2] = v.z;
               normals.transform(part.nrm[i * 3], part.nrm[i * 3 + 1], part.nrm[i * 3 + 2], v);
               v.normalize();
               turned[i * 3] = v.x;
               turned[i * 3 + 1] = v.y;
               turned[i * 3 + 2] = v.z;
            }
            int[] tri = part.triangles;
            for (int k = 0; k + 2 < tri.length; k += 3) {
               // Drawn as quads with the last corner twice.
               vertex(out, part, colours, tri[k], light);
               vertex(out, part, colours, tri[k + 1], light);
               vertex(out, part, colours, tri[k + 2], light);
               vertex(out, part, colours, tri[k + 2], light);
            }
         }
      }
   }

   /**
    * A tinted part's colour: its grey says how light the ribbon is there (0.82 is plain, above that a
    * sheen), times the colour picked. Very dark colours keep a little light so folds still show. Same
    * rule as preview.js.
    */
   private static int tinted(int argb, int rgb) {
      float k = (argb & 255) / 255.0F / 0.82F;
      int out = 0xFF000000;
      for (int shift = 16; shift >= 0; shift -= 8) {
         float t = Math.max((rgb >> shift & 255) / 255.0F, 36.0F / 255.0F);
         float c = Math.min(1.0F, t * Math.min(k, 1.0F) + Math.max(0.0F, k - 1.0F) * 1.4F);
         out |= Math.round(c * 255.0F) << shift;
      }
      return out;
   }

   private static void vertex(VertexConsumer out, CosmeticModels.Part part, int[] colours, int i, int light) {
      // One call per element rather than the all-in-one addVertex: VulkanMod's version of that one writes
      // the colour without Minecraft's byte-order conversion, which swaps red and blue (cosmetics went blue).
      out.addVertex(placed[i * 3], placed[i * 3 + 1], placed[i * 3 + 2])
         .setColor(colours[i])
         .setUv(part.uv[i * 2], part.uv[i * 2 + 1])
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(turned[i * 3], turned[i * 3 + 1], turned[i * 3 + 2]);
   }

   /** A point of a part (x flipped for the mirrored copy), animated, in Minecraft's model space (blocks). */
   private static float[] place(float x, float y, float z, CosmeticModels.Part part, int side, Gait g, Motion m, Placement at) {
      float[] q = jointed(new float[]{x * side, y, z}, part, side, g, m);
      if (g.roll != 0.0F) {
         rotZ(q, g.roll);
      }
      q[1] += g.y;
      return new float[]{(at.x + q[0] * at.scale) / 16.0F, (at.y - q[1] * at.scale) / 16.0F, (at.z + q[2] * at.scale) / 16.0F};
   }

   // ---------- Animation (same rules as preview.js) ----------

   private static Gait gait(String gait, Motion m) {
      Gait g = new Gait();
      float t = m.t(), pos = m.walkPos(), spd = m.walkSpeed();
      switch (gait) {
         case "walk" -> g.y = Math.abs(sin(pos * 1.4F)) * 0.5F * spd;
         case "hop" -> {
            float h = Math.abs(sin(pos * 0.7F)) * 2.2F * spd;
            float c = t % 2.6F;
            if (c < 0.45F) {
               h += sin(c / 0.45F * PI) * 1.1F * (1.0F - spd);
            }
            g.y = h;
            g.squish = 0.1F * (1.0F - Math.min(1.0F, h / 0.5F)) - 0.06F * Math.min(1.0F, h);
         }
         case "waddle" -> {
            g.roll = sin(pos * 1.4F) * 0.22F * spd + sin(t * 1.1F) * 0.03F;
            g.y = Math.abs(sin(pos * 1.4F)) * 0.2F * spd;
         }
         case "hover" -> g.y = sin(t * 2.0F) * 0.7F;
         default -> {
         }
      }
      return g;
   }

   /**
    * A point moved by its part's animation and fixed turn around the part's pivot, then by its parent's.
    * A mirrored copy (side -1) turns the other way about y and z.
    */
   private static float[] jointed(float[] p, CosmeticModels.Part part, int side, Gait g, Motion m) {
      float x = p[0], y = p[1], z = p[2];
      float t = m.t(), pos = m.walkPos(), spd = m.walkSpeed();
      float px = part.px * side, py = part.py, pz = part.pz;
      float[] d = {x - px, y - py, z - pz};
      switch (part.anim) {
         case "bob" -> d[1] += sin(t * 2.2F) * 0.35F;
         case "wingInner" -> {
            rotY(d, (sin(t * 2.2F) * 0.16F + spd * 0.15F) * side);
            rotZ(d, sin(t * 2.2F) * 0.1F * side);
         }
         case "wingOuter" -> {
            rotY(d, sin(t * 2.2F - 0.7F) * 0.24F * side);
            rotZ(d, sin(t * 2.2F - 0.7F) * 0.08F * side);
         }
         case "wing" -> rotY(d, (0.15F + sin(t * 2.4F) * 0.15F + spd * 0.15F) * side);
         case "flap" -> rotZ(d, (0.25F + sin(t * (8.0F + 6.0F * spd)) * 0.55F) * side);
         case "leg" -> rotX(d, cos(pos * 1.4F + (part.phase + (side < 0 ? 1.0F : 0.0F)) * PI) * 0.9F * spd);
         case "tail" -> rotY(d, sin(t * (3.0F + 6.0F * spd)) * (0.35F + 0.15F * spd));
         case "head" -> {
            rotY(d, sin(t * 0.45F) * 0.35F * (1.0F - spd));
            rotX(d, sin(t * 1.3F) * 0.06F + sin(pos * 2.8F) * 0.08F * spd);
         }
         case "peck" -> {
            float c = t % 3.2F;
            float peck = c < 0.5F ? -sin(c / 0.5F * PI) * 0.7F * (1.0F - spd) : 0.0F;
            rotY(d, sin(t * 0.6F) * 0.3F * (1.0F - spd));
            rotX(d, peck + sin(pos * 2.8F) * 0.1F * spd);
         }
         case "ear" -> {
            rotX(d, sin(t * 2.3F) * 0.08F + spd * 0.6F);
            rotZ(d, (t % 2.9F < 0.15F ? 0.25F : 0.0F) * side);
         }
         case "flipper" -> rotZ(d, (0.1F + sin(t * 1.5F) * 0.05F + Math.abs(sin(pos * 1.4F)) * 0.5F * spd) * side);
         // Movements for newer cosmetics; each can be made faster (speed) or bigger (amount) per part.
         case "spin" -> rotY(d, t * 1.6F * part.speed * side);
         case "orbit" -> {
            float a = t * 1.4F * part.speed;
            d[0] += sin(a) * 1.5F * part.amount * side;
            d[1] += sin(a * 2.0F) * 0.3F * part.amount;
            d[2] += (cos(a) - 1.0F) * 1.5F * part.amount;
         }
         case "sway" -> rotZ(d, sin(t * 1.8F * part.speed) * 0.18F * part.amount * side);
         case "pulse" -> {
            float k = 1.0F + sin(t * 3.0F * part.speed) * 0.06F * part.amount;
            d[0] *= k;
            d[1] *= k;
            d[2] *= k;
         }
         case "float" -> {
            d[1] += sin(t * 1.5F * part.speed) * 0.5F * part.amount;
            rotZ(d, sin(t * 0.9F * part.speed) * 0.06F * part.amount * side);
            rotX(d, cos(t * 1.1F * part.speed) * 0.05F * part.amount);
         }
         case "flutter" -> rotY(d, (0.2F + sin(t * 18.0F * part.speed) * 0.45F) * part.amount * side);
         case "wag" -> rotY(d, sin(t * (9.0F + 6.0F * spd) * part.speed) * 0.5F * part.amount);
         case "squish" -> {
            d[0] *= 1.0F - g.squish / 2.0F;
            d[1] *= 1.0F + g.squish;
            d[2] *= 1.0F - g.squish / 2.0F;
         }
         default -> {
         }
      }
      rotX(d, part.rx);
      rotY(d, part.ry * side);
      rotZ(d, part.rz * side);
      float[] q = {px + d[0], py + d[1], pz + d[2]};
      return part.parent != null ? jointed(q, part.parent, side, g, m) : q;
   }

   private static void rotX(float[] d, float a) {
      float c = cos(a), s = sin(a), y = d[1], z = d[2];
      d[1] = y * c - z * s;
      d[2] = y * s + z * c;
   }

   private static void rotY(float[] d, float a) {
      float c = cos(a), s = sin(a), x = d[0], z = d[2];
      d[0] = x * c - z * s;
      d[2] = x * s + z * c;
   }

   private static void rotZ(float[] d, float a) {
      float c = cos(a), s = sin(a), x = d[0], y = d[1];
      d[0] = x * c - y * s;
      d[1] = x * s + y * c;
   }

   private static float sin(float a) {
      return (float)Math.sin(a);
   }

   private static float cos(float a) {
      return (float)Math.cos(a);
   }
}
