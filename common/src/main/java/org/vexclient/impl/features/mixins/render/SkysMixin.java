package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.SkyRenderer;
import org.vexclient.impl.features.sky.SkyBox;
import org.vexclient.mod.mods.SkysMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skys: draws the custom sky instead of the sky disc and hides vanilla's sunset glow and stars. */
@Mixin(SkyRenderer.class)
public abstract class SkysMixin {
   /** 26.3 draws the whole sky in one pass; the cube has to go down before that pass opens. */
   @Inject(method = "render", at = @At("HEAD"), require = 0)
   private void vex$skyBoxEarly(CallbackInfo ci) {
      if (SkysMod.active()) {
         SkyBox.renderEarly();
      }
   }

   @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
   private void vex$skyBox(CallbackInfo ci) {
      if (SkysMod.active()) {
         SkyBox.renderInPlaceOfDisc();
         ci.cancel();
      }
   }

   /** The Nether has no sky; while Skys is on, give it a normal one so the custom sky can replace it. */
   @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;skybox()Lnet/minecraft/world/level/dimension/DimensionType$Skybox;"))
   private DimensionType.Skybox vex$skyEverywhere(DimensionType type) {
      return SkysMod.skyboxFor(type.skybox());
   }

   /** Worlds with the End's dark sky (including the End itself) draw this instead of the sky disc. */
   @Inject(method = "renderEndSky", at = @At("HEAD"), cancellable = true)
   private void vex$skyBoxForEndSky(CallbackInfo ci) {
      if (SkysMod.active()) {
         SkyBox.renderInPlaceOfDisc();
         ci.cancel();
      }
   }

   @Inject(method = {"renderSunriseAndSunset", "renderDarkDisc", "renderStars", "renderEndFlash"}, at = @At("HEAD"), cancellable = true)
   private void vex$hideVanillaSky(CallbackInfo ci) {
      if (SkysMod.active()) {
         ci.cancel();
      }
   }

   @Inject(method = {"renderSun", "renderMoon"}, at = @At("HEAD"), cancellable = true)
   private void vex$hideSunAndMoon(CallbackInfo ci) {
      if (SkysMod.hideSunAndMoon()) {
         ci.cancel();
      }
   }
}
