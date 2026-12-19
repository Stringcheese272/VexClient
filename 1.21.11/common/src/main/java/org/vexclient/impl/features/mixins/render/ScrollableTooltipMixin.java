package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.ScrollableTooltipsMod;

/** Scrollable Tooltips: moves item tooltips by how far they've been scrolled. */
@Mixin(DefaultTooltipPositioner.class)
public class ScrollableTooltipMixin {
   @Inject(method = "positionTooltip(IIIIII)Lorg/joml/Vector2ic;", at = @At("RETURN"), cancellable = true)
   private void vex$scroll(int screenWidth, int screenHeight, int mouseX, int mouseY, int tooltipWidth, int tooltipHeight, CallbackInfoReturnable<Vector2ic> cir) {
      int shift = ScrollableTooltipsMod.shift(mouseX, mouseY, tooltipHeight, screenHeight);
      if (shift != 0) {
         Vector2ic at = cir.getReturnValue();
         cir.setReturnValue(new Vector2i(at.x(), at.y() + shift));
      }
   }
}
