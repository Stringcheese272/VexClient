package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.LevelRenderer;
import org.vexclient.mod.mods.BlockHighlightMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Block Highlight: swaps the color and thickness Minecraft draws the block outline with. */
@Mixin(LevelRenderer.class)
public abstract class BlockHighlightMixin {
   @ModifyVariable(method = {"renderHitOutline", "submitHitOutline"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int vex$outlineColor(int color) {
      return BlockHighlightMod.color(color);
   }

   @ModifyVariable(method = {"renderHitOutline", "submitHitOutline"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private float vex$outlineWidth(float width) {
      return BlockHighlightMod.width(width);
   }
}
