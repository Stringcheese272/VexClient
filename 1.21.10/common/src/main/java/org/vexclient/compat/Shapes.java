package org.vexclient.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Boxes, arrows and labels drawn in the world (1.21.10 and older). Modules add shapes while the frame's
 * debug shapes are drawn (see BlockHighlightFillMixin), and draw() puts them on screen. Before 1.21.11
 * lines have one width, and only labels can show through blocks.
 */
public final class Shapes {
   private record Box(AABB box, int fill, int stroke) {
   }

   private record Line(Vec3 from, Vec3 to, int color) {
   }

   private record Label(String text, Vec3 at, int color, float scale, boolean onTop) {
   }

   private static final List<Box> BOXES = new ArrayList<>();
   private static final List<Line> LINES = new ArrayList<>();
   private static final List<Label> LABELS = new ArrayList<>();

   private Shapes() {
   }

   public static void box(AABB box, int fill, int stroke, float lineWidth, boolean onTop) {
      BOXES.add(new Box(box, fill, stroke));
   }

   public static void arrow(Vec3 from, Vec3 to, int color, float lineWidth) {
      LINES.add(new Line(from, to, color));
      Vec3 dir = to.subtract(from);
      double length = dir.length();
      if (length < 1.0E-4) {
         return;
      }
      // Two short strokes back from the tip make the head.
      Vec3 back = dir.scale(-Math.min(0.25, length * 0.3) / length);
      Vec3 side = dir.cross(Math.abs(dir.y) > 0.9 * length ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize().scale(back.length() * 0.5);
      LINES.add(new Line(to, to.add(back).add(side), color));
      LINES.add(new Line(to, to.add(back).subtract(side), color));
   }

   public static void text(String text, Vec3 at, int color, float scale, boolean onTop) {
      LABELS.add(new Label(text, at, color, scale, onTop));
   }

   /** Draws and forgets everything added since the last call. */
   public static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, double camX, double camY, double camZ) {
      if (BOXES.isEmpty() && LINES.isEmpty() && LABELS.isEmpty()) {
         return;
      }
      pose.pushPose();
      pose.translate(-camX, -camY, -camZ);
      VertexConsumer fill = buffers.getBuffer(RenderType.debugFilledBox());
      for (Box b : BOXES) {
         if (b.fill != 0) {
            AABB a = b.box;
            ShapeRenderer.addChainedFilledBoxVertices(pose, fill, (float)a.minX, (float)a.minY, (float)a.minZ, (float)a.maxX, (float)a.maxY, (float)a.maxZ, r(b.fill), g(b.fill), bl(b.fill), al(b.fill));
         }
      }
      buffers.endBatch(RenderType.debugFilledBox());
      VertexConsumer lines = buffers.getBuffer(RenderType.lines());
      for (Box b : BOXES) {
         if (b.stroke != 0) {
            AABB a = b.box;
            ShapeRenderer.renderLineBox(pose.last(), lines, a.minX, a.minY, a.minZ, a.maxX, a.maxY, a.maxZ, r(b.stroke), g(b.stroke), bl(b.stroke), al(b.stroke));
         }
      }
      for (Line l : LINES) {
         ShapeRenderer.renderVector(pose, lines, new Vector3f((float)l.from.x, (float)l.from.y, (float)l.from.z), l.to.subtract(l.from), l.color);
      }
      buffers.endBatch(RenderType.lines());
      pose.popPose();
      for (Label l : LABELS) {
         DebugRenderer.renderFloatingText(pose, buffers, l.text, l.at.x, l.at.y, l.at.z, l.color, l.scale * 0.025F, true, 0.0F, l.onTop);
      }
      buffers.endBatch();
      BOXES.clear();
      LINES.clear();
      LABELS.clear();
   }

   private static float r(int c) {
      return (c >> 16 & 255) / 255.0F;
   }

   private static float g(int c) {
      return (c >> 8 & 255) / 255.0F;
   }

   private static float bl(int c) {
      return (c & 255) / 255.0F;
   }

   private static float al(int c) {
      return (c >>> 24) / 255.0F;
   }
}
