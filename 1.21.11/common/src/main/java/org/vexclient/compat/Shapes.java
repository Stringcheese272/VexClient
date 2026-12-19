package org.vexclient.compat;

import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Boxes, arrows and labels drawn in the world, for the modules that draw them (hitboxes, waypoints, light
 * overlay, ...). Minecraft changed how these are drawn in 1.21.11, so older version folders have their own
 * copy of this class. Colors are ARGB; a color of 0 leaves that part out. Call only while Minecraft is
 * collecting the frame's debug shapes (see BlockHighlightFillMixin).
 */
public final class Shapes {
   private Shapes() {
   }

   public static void box(AABB box, int fill, int stroke, float lineWidth, boolean onTop) {
      GizmoStyle style = stroke == 0 ? GizmoStyle.fill(fill) : fill == 0 ? GizmoStyle.stroke(stroke, lineWidth) : GizmoStyle.strokeAndFill(stroke, lineWidth, fill);
      top(Gizmos.cuboid(box, style), onTop);
   }

   public static void arrow(Vec3 from, Vec3 to, int color, float lineWidth) {
      Gizmos.arrow(from, to, color, lineWidth);
   }

   public static void text(String text, Vec3 at, int color, float scale, boolean onTop) {
      top(Gizmos.billboardText(text, at, TextGizmo.Style.forColorAndCentered(color).withScale(scale)), onTop);
   }

   private static void top(GizmoProperties shape, boolean onTop) {
      if (onTop) {
         shape.setAlwaysOnTop();
      }
   }
}
