package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.CrystalOptimizer;

/** Crystal Optimizer: notices a hit on an end crystal right after it's sent. */
@Mixin(MultiPlayerGameMode.class)
public abstract class CrystalAttackMixin {
   @Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;attack(Lnet/minecraft/world/entity/Entity;)V", shift = At.Shift.AFTER))
   private void vex$crystalHit(Player player, Entity target, CallbackInfo ci) {
      CrystalOptimizer.attacked(target);
   }
}
