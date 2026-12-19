package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.vexclient.impl.features.CombatTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records attacks for the Combo and Reach HUDs. */
@Mixin(MultiPlayerGameMode.class)
public abstract class AttackMixin {
   @Inject(method = "attack", at = @At("HEAD"))
   private void vex$onAttack(Player player, Entity target, CallbackInfo ci) {
      CombatTracker.onAttack(target);
   }
}
