package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.MouseHandler;
import org.vexclient.mod.mods.ZoomMod;
import org.vexclient.core.VexClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the Zoom mod use the mouse wheel while zooming, instead of changing the hotbar slot. */
@Mixin(MouseHandler.class)
public abstract class MouseScrollMixin {
   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void vex$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (org.vexclient.impl.compat.McCompat.screen() == null && ZoomMod.onScroll(vertical)) {
         ci.cancel();
      }
   }
}
