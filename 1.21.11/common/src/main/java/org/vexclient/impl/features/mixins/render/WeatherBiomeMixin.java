package org.vexclient.impl.features.mixins.render;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.WeatherChangerMod;

/** Weather Changer: rain or snow, as picked, wherever it is drawn. */
@Mixin(Biome.class)
public abstract class WeatherBiomeMixin {
   @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true)
   private void vex$precipitation(BlockPos pos, int seaLevel, CallbackInfoReturnable<Biome.Precipitation> cir) {
      Biome.Precipitation p = WeatherChangerMod.precipitation(cir.getReturnValue());
      if (p != null) {
         cir.setReturnValue(p);
      }
   }
}
