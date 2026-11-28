package org.vexclient.impl.features.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.vexclient.common.feature.NetworkFeature;

public class NetworkFeatureImpl implements NetworkFeature {
   private final Minecraft mc;

   public NetworkFeatureImpl(Minecraft mc) {
      this.mc = mc;
   }

   public boolean hasNetwork() {
      return this.mc.getConnection() != null;
   }

   public int getPing() {
      if (this.mc.player != null && this.mc.getConnection() != null) {
         PlayerInfo entry = this.mc.getConnection().getPlayerInfo(this.mc.player.getUUID());
         return entry != null ? entry.getLatency() : -1;
      } else {
         return -1;
      }
   }
}
