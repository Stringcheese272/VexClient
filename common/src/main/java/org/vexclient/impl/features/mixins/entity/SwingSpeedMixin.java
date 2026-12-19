package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.vexclient.mod.mods.SwingSpeedMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swing Speed: changes the length of your own arm swing animation. */
@Mixin(LivingEntity.class)
public abstract class SwingSpeedMixin {
   @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
   private void vex$swingSpeed(CallbackInfoReturnable<Integer> cir) {
      if ((Object)this == Minecraft.getInstance().player) {
         cir.setReturnValue(SwingSpeedMod.swingDuration(cir.getReturnValueI()));
      }
   }
}
