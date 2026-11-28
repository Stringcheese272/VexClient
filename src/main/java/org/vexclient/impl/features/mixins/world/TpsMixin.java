package org.vexclient.impl.features.mixins.world;

import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.vexclient.mod.mods.TpsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPacketListener.class})
public class TpsMixin {
   @Inject(
      method = {"handleSetTime"},
      at = {@At("HEAD")}
   )
   private void onWorldTimeUpdate(ClientboundSetTimePacket packet, CallbackInfo ci) {
      TpsMod.onTimePacket(packet.gameTime());
   }
}
