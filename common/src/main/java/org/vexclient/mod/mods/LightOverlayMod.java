package org.vexclient.mod.mods;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Marks the blocks around you where monsters can spawn: red where it's dark all the time, yellow where
 * only the sky lights it (so mobs spawn there at night).
 */
public class LightOverlayMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty radius = Property.integer(16).range(4, 32);
   private static final BoolProperty showNight = Property.bool(true);
   private static final ColorProperty alwaysColor = Property.color(0x66FF2020);
   private static final ColorProperty nightColor = Property.color(0x55FFD020);
   /** Spots found at the last scan: block position and whether it's only dark at night. */
   private static List<long[]> spots = new ArrayList<>();
   private static int scanTicks;

   public LightOverlayMod() {
      super((new ModSpec("Light Overlay", "lightoverlay")).description("Shows where monsters can spawn around you").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         radius.named("Range").description("How many blocks around you to check"),
         showNight.named("Show night spawns").description("Also mark spots only dark at night (yellow)"),
         alwaysColor.named("Always dark color").description("Spots dark all the time"),
         nightColor.named("Night color").description("Spots dark only at night"));
   }

   public void tick() {
      if (scanTicks-- > 0) {
         return;
      }
      scanTicks = 10;
      Minecraft mc = Minecraft.getInstance();
      List<long[]> found = new ArrayList<>();
      if (mc.level == null || mc.player == null) {
         spots = found;
         return;
      }
      BlockPos center = mc.player.blockPosition();
      int r = radius.value;
      BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
      BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
      for (int dx = -r; dx <= r; ++dx) {
         for (int dz = -r; dz <= r; ++dz) {
            for (int dy = -8; dy <= 8; ++dy) {
               pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
               below.set(pos.getX(), pos.getY() - 1, pos.getZ());
               BlockState here = mc.level.getBlockState(pos);
               BlockState ground = mc.level.getBlockState(below);
               // Room to stand, on a solid top, with no block light.
               if (!here.getCollisionShape(mc.level, pos).isEmpty() || !here.getFluidState().isEmpty()
                  || !ground.isFaceSturdy(mc.level, below, Direction.UP) || mc.level.getBrightness(LightLayer.BLOCK, pos) > 0) {
                  continue;
               }
               boolean nightOnly = mc.level.getBrightness(LightLayer.SKY, pos) > 0;
               if (nightOnly && !showNight.value) {
                  continue;
               }
               found.add(new long[]{pos.asLong(), nightOnly ? 1L : 0L});
            }
         }
      }
      spots = found;
   }

   /** Draws the marks; called while Minecraft collects the frame's debug shapes. */
   public static void emit() {
      if (!enabled.value) {
         return;
      }
      GizmoStyle always = GizmoStyle.fill(alwaysColor.value);
      GizmoStyle night = GizmoStyle.fill(nightColor.value);
      for (long[] spot : spots) {
         BlockPos p = BlockPos.of(spot[0]);
         Gizmos.cuboid(new AABB(p.getX() + 0.1, p.getY() + 0.01, p.getZ() + 0.1, p.getX() + 0.9, p.getY() + 0.03, p.getZ() + 0.9), spot[1] == 1L ? night : always);
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e) {
         spots = new ArrayList<>();
      }
   }
}
