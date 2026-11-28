package org.vexclient.impl.features.world;

import net.minecraft.client.Minecraft;
import org.vexclient.common.feature.WorldFeature;

public class WorldFeatureImpl implements WorldFeature {
   private final Minecraft mc;

   public WorldFeatureImpl(Minecraft mc) {
      this.mc = mc;
   }

   public boolean hasWorld() {
      return this.mc.level != null;
   }

   public long getWorldAge() {
      return this.hasWorld() ? this.mc.level.getLevelData().getGameTime() : 0L;
   }
}
