package org.vexclient.impl.features.mixins.entity;

import net.minecraft.world.entity.LivingEntity;
import org.vexclient.impl.features.ragdoll.Ragdolls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ragdoll: no death poof where the corpse was, since its ragdoll is still lying there. */
@Mixin(LivingEntity.class)
public abstract class RagdollPoofMixin {
   @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
   private void vex$noPoof(CallbackInfo ci) {
      if (Ragdolls.isRagdolled((LivingEntity)(Object)this)) {
         ci.cancel();
      }
   }
}
