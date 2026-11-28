package org.vexclient.impl.features.mixins.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.vexclient.mod.mods.TotemPopsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Totem Pops: when a player's totem pops, Minecraft starts the totem particles on them. That's the
 * only particle emitter this method makes, so count a pop for that player there.
 */
@Mixin(ClientPacketListener.class)
public abstract class TotemPopMixin {
   @Inject(
      method = "handleEntityEvent(Lnet/minecraft/network/protocol/game/ClientboundEntityEventPacket;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V")
   )
   private void vex$countPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
      if (Minecraft.getInstance().level != null) {
         TotemPopsMod.onAnyPop(packet.getEntity(Minecraft.getInstance().level));
      }
   }
}
