package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.vexclient.mod.mods.PvpVisualsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** PvP Visuals, small totem pop: shrinks the totem that flies up the screen (its one scale call). */
@Mixin(ScreenEffectRenderer.class)
public abstract class PvpTotemMixin {
   private static final String SCALE = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V";

   @ModifyArg(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = SCALE), index = 0)
   private float vex$totemX(float x) {
      return x * PvpVisualsMod.totemScale();
   }

   @ModifyArg(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = SCALE), index = 1)
   private float vex$totemY(float y) {
      return y * PvpVisualsMod.totemScale();
   }

   @ModifyArg(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = SCALE), index = 2)
   private float vex$totemZ(float z) {
      return z * PvpVisualsMod.totemScale();
   }
}
