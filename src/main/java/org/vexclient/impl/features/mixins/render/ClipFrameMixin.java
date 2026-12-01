package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.clips.FrameGrabber;

/** Clipping: hands each finished frame (world, HUD and menus) to the instant replay. */
@Mixin(Minecraft.class)
public abstract class ClipFrameMixin {
   @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V", shift = At.Shift.AFTER))
   private void vex$clipFrame(boolean tick, CallbackInfo ci) {
      FrameGrabber.frameDone();
   }
}
