package org.vexclient.impl.features.mixins.entity;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.vexclient.mod.mods.PvpVisualsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PvP Visuals, no nausea / no darkness: on your own client, your player reports not having those
 * effects, which is all their screen effects read. Nausea and darkness don't change gameplay.
 */
@Mixin(LivingEntity.class)
public abstract class PvpEffectsMixin {
   @Inject(method = "hasEffect", at = @At("RETURN"), cancellable = true)
   private void vex$hideHas(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
      if (cir.getReturnValueZ() && PvpVisualsMod.hideEffect((LivingEntity)(Object)this, effect)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "getEffect", at = @At("RETURN"), cancellable = true)
   private void vex$hideGet(Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> cir) {
      if (cir.getReturnValue() != null && PvpVisualsMod.hideEffect((LivingEntity)(Object)this, effect)) {
         cir.setReturnValue(null);
      }
   }

   @Inject(method = "getEffectBlendFactor", at = @At("RETURN"), cancellable = true)
   private void vex$hideBlend(Holder<MobEffect> effect, float partialTick, CallbackInfoReturnable<Float> cir) {
      if (cir.getReturnValueF() > 0.0F && PvpVisualsMod.hideEffect((LivingEntity)(Object)this, effect)) {
         cir.setReturnValue(0.0F);
      }
   }
}
