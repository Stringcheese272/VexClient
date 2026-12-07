package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.WeatherChangerMod;

/** Weather Changer: the client's world reports the picked weather; the server's stays real. */
@Mixin(Level.class)
public abstract class WeatherLevelMixin {
   @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
   private void vex$rain(float partialTick, CallbackInfoReturnable<Float> cir) {
      if ((Object)this instanceof ClientLevel) {
         float v = WeatherChangerMod.rainLevel();
         if (v >= 0.0F) {
            cir.setReturnValue(v);
         }
      }
   }

   @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
   private void vex$thunder(float partialTick, CallbackInfoReturnable<Float> cir) {
      if ((Object)this instanceof ClientLevel) {
         float v = WeatherChangerMod.thunderLevel();
         if (v >= 0.0F) {
            cir.setReturnValue(v);
         }
      }
   }
}
