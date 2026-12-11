package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Shows the height you can't build past as a see-through sheet when you get close to it: the world's
 * build limit, or a height you set (minigame servers often have a lower one).
 */
public class HeightOverlayMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty custom = Property.bool(false);
   private static final IntProperty height = Property.integer(100).range(-64, 320);
   private static final IntProperty showWithin = Property.integer(10).range(2, 64);
   private static final ColorProperty color = Property.color(0x40FF3030);

   public HeightOverlayMod() {
      super((new ModSpec("Height Overlay", "heightoverlay")).description("Shows the build height limit when you get close to it").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         custom.named("Custom height").description("Use your own height instead of the world's build limit"),
         height.named("Height").description("The height to show when Custom height is on"),
         showWithin.named("Show within").description("Show the sheet when you're this many blocks from it"),
         color.named("Color").description("The sheet's color"));
   }

   /** Draws the sheet; called while Minecraft collects the frame's debug shapes. */
   public static void emit() {
      Minecraft mc = Minecraft.getInstance();
      if (!enabled.value || mc.level == null || mc.player == null) {
         return;
      }
      int limit = custom.value ? height.value : mc.level.getMaxY() + 1;
      double y = mc.player.getY();
      if (Math.abs(limit - y) > showWithin.value) {
         return;
      }
      double x = mc.player.getX(), z = mc.player.getZ();
      double r = 12.0;
      Gizmos.cuboid(new AABB(x - r, limit, z - r, x + r, limit + 0.02, z + r), GizmoStyle.fill(color.value));
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
