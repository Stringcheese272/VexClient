package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.NoParticlesMod;

/** No Particles: leaves no rain or snow columns to draw, and no rain splashes. */
@Mixin(WeatherEffectRenderer.class)
public class NoWeatherMixin {
   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void vex$noWeather(CallbackInfo ci, @Local(argsOnly = true) WeatherRenderState state) {
      if (NoParticlesMod.hideWeather()) {
         state.rainColumns.clear();
         state.snowColumns.clear();
         state.intensity = 0.0F;
      }
   }

   // Only some versions spawn splashes here; elsewhere there is nothing to stop.
   @Inject(method = "tickRainParticles", at = @At("HEAD"), cancellable = true, require = 0)
   private void vex$noSplashes(CallbackInfo ci) {
      if (NoParticlesMod.hideWeather()) {
         ci.cancel();
      }
   }
}
