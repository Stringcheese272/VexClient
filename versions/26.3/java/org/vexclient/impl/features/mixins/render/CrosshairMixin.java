package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.vexclient.mod.mods.CrosshairMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Swaps the vanilla crosshair image (the first sprite drawn in renderCrosshair) for the custom one,
 * in the same spot. Vanilla's attack indicator below it is untouched.
 */
@Mixin(Hud.class)
public abstract class CrosshairMixin {
   @WrapWithCondition(
      method = "extractCrosshair",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 0)
   )
   private boolean vex$customCrosshair(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
      if (!CrosshairMod.replacesVanilla()) {
         return true;
      }
      CrosshairMod.draw(graphics, pipeline, sprite, x, y, width, height);
      return false;
   }
}
