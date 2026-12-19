package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Recolors and thickens the outline around the block you're looking at, and can fill it in. */
public class BlockHighlightMod extends Mod {
   /** Vanilla's black backing line drawn under the outline when High Contrast Block Outline is on. */
   private static final int HIGH_CONTRAST_BACKING = 0xFF000000;
   private static final float HIGH_CONTRAST_WIDTH = 7.0F;
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty outline = Property.bool(true);
   private static final ColorProperty outlineColor = Property.color(0xFFB9CCE4);
   private static final FloatProperty lineWidth = Property.floatProp(3.0F).range(1.0F, 10.0F, 0.5F);
   private static final BoolProperty fill = Property.bool(true);
   private static final ColorProperty fillColor = Property.color(0x40B9CCE4);

   public BlockHighlightMod() {
      super((new ModSpec("Block Highlight", "blockhighlight")).description("Change the outline around the block you're looking at").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         outline.named("Outline").description("Show the outline around the block"),
         outlineColor.named("Outline color").description("Color of the outline"),
         lineWidth.named("Line width").description("Thickness of the outline"),
         fill.named("Fill").description("Fill in the block you're looking at"),
         fillColor.named("Fill color").description("Color of the fill; lower its opacity to see through it"));
   }

   /** The outline color Minecraft should use instead of its own. */
   public static int color(int vanilla) {
      if (!enabled.value || vanilla == HIGH_CONTRAST_BACKING) {
         return vanilla;
      }
      return outline.value ? outlineColor.value : 0;
   }

   /** The outline thickness Minecraft should use instead of its own. */
   public static float width(float vanilla) {
      if (!enabled.value || vanilla == HIGH_CONTRAST_WIDTH) {
         return vanilla;
      }
      return lineWidth.value;
   }

   /** Adds the fill for the targeted block; called while Minecraft collects this frame's shapes. */
   public static void emitFill() {
      if (!enabled.value || !fill.value || (fillColor.value >>> 24) == 0) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      HitResult hit = mc.hitResult;
      if (mc.level == null || mc.player == null || org.vexclient.impl.compat.McCompat.hudHidden() || mc.player.isSpectator()
         || !(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
         return;
      }
      BlockPos pos = blockHit.getBlockPos();
      BlockState state = mc.level.getBlockState(pos);
      if (state.isAir() || !mc.level.getWorldBorder().isWithinBounds(pos)) {
         return;
      }
      VoxelShape shape = state.getShape(mc.level, pos, CollisionContext.of(mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player));
      if (shape.isEmpty()) {
         return;
      }
      GizmoStyle style = GizmoStyle.fill(fillColor.value);
      for (AABB box : shape.toAabbs()) {
         // A hair bigger than the block so the fill doesn't flicker against its faces.
         Gizmos.cuboid(box.move(pos).inflate(0.002), style);
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
