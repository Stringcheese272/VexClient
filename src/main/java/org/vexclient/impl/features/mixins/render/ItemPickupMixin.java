package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.particle.ItemPickupParticle;
import org.vexclient.mod.mods.ItemPhysicsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Item Physics: slows down the animation of a picked-up item flying into you, so you can see it go
 * into your inventory instead of vanishing (vanilla's lasts only 3 ticks).
 */
@Mixin(ItemPickupParticle.class)
public abstract class ItemPickupMixin {
   @ModifyConstant(method = "tick", constant = @Constant(intValue = 3))
   private int vex$pickupLifetime(int vanilla) {
      return ItemPhysicsMod.pickupTicks(vanilla);
   }
}
