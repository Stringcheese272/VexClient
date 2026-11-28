package org.vexclient.impl.features.mixins.render;

import org.vexclient.mod.mods.ItemPhysicsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Item Physics: spreads the picked-up item's flight over the longer animation (see ItemPickupMixin). */
@Mixin(targets = "net.minecraft.client.particle.ItemPickupParticleGroup$ParticleInstance")
public abstract class ItemPickupProgressMixin {
   @ModifyConstant(method = "fromParticle", constant = @Constant(floatValue = 3.0F))
   private static float vex$pickupProgress(float vanilla) {
      return ItemPhysicsMod.pickupTicks((int)vanilla);
   }
}
