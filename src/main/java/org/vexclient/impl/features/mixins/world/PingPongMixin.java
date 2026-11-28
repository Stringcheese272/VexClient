package org.vexclient.impl.features.mixins.world;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import org.vexclient.mod.mods.PingMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ping Display: the server's reply to a ping gives the round-trip time. */
@Mixin(ClientPacketListener.class)
public abstract class PingPongMixin {
   @Inject(method = "handlePongResponse", at = @At("HEAD"))
   private void vex$measurePing(ClientboundPongResponsePacket packet, CallbackInfo ci) {
      PingMod.onPong(packet.time());
   }
}
