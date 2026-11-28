package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ItemPickupParticle;
import org.vexclient.mod.mods.NoParticlesMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops every new particle (except picked-up items) while the No Particles mod is on. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
   @Inject(method = "add", at = @At("HEAD"), cancellable = true)
   private void vex$blockParticle(Particle particle, CallbackInfo ci) {
      // Picked-up items flying into you are shown as a particle too; keep those.
      if (NoParticlesMod.isActive() && !(particle instanceof ItemPickupParticle)) {
         ci.cancel();
      }
   }
}
