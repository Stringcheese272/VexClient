package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import org.vexclient.impl.features.render.ZoomFov;
import org.vexclient.impl.ui.VexScreenFabric;
import org.vexclient.impl.ui.Screens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameRenderer.class})
public class GameRendererMixin {
   @Inject(
      method = {"getFov"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void onGetFov(net.minecraft.client.Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
      float fov = (Float)cir.getReturnValue();
      // The world's view (not the hand's) follows FOV Changer.
      cir.setReturnValue(ZoomFov.apply(useFovSetting ? org.vexclient.mod.mods.FovChangerMod.apply(fov) : fov));
   }

   /** Hurt Cam: no tilt when you take damage. */
   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void vex$noHurtCam(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      if (org.vexclient.mod.mods.HurtCamMod.removesShake()) {
         ci.cancel();
      }
   }

   @Redirect(
      method = {"render"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/client/Options;getMenuBackgroundBlurriness()I"
)}
   )
   private int useVexBlur(Options options) {
      Screen var3 = Screens.current();
      if (var3 instanceof VexScreenFabric vexScreen) {
         return vexScreen.screen.getBackgroundBlur();
      } else {
         return options.getMenuBackgroundBlurriness();
      }
   }
}
