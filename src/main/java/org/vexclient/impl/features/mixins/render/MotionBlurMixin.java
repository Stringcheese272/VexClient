package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.render.MotionBlurRenderer;

/** Applies motion blur right after the world is drawn, so the HUD and menus stay sharp. */
@Mixin(GameRenderer.class)
public class MotionBlurMixin {
   @Inject(
      method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER)
   )
   private void vex$motionBlur(CallbackInfo ci) {
      MotionBlurRenderer.apply();
   }
}
