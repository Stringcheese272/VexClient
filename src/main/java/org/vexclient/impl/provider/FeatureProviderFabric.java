package org.vexclient.impl.provider;

import net.minecraft.client.Minecraft;
import org.vexclient.common.feature.EntityFeature;
import org.vexclient.common.feature.NetworkFeature;
import org.vexclient.common.feature.PlayerFeature;
import org.vexclient.common.feature.RenderFeature;
import org.vexclient.common.feature.WorldFeature;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.impl.features.entity.EntityFeatureImpl;
import org.vexclient.impl.features.network.NetworkFeatureImpl;
import org.vexclient.impl.features.player.PlayerFeatureImpl;
import org.vexclient.impl.features.render.RenderFeatureImpl;
import org.vexclient.impl.features.world.WorldFeatureImpl;

public class FeatureProviderFabric implements FeatureProvider {
   private final PlayerFeature player;
   private final WorldFeature world;
   private final EntityFeature entity;
   private final RenderFeature render;
   private final NetworkFeature network;

   public FeatureProviderFabric(Minecraft mc) {
      this.player = new PlayerFeatureImpl(mc);
      this.world = new WorldFeatureImpl(mc);
      this.entity = new EntityFeatureImpl(mc);
      this.render = new RenderFeatureImpl(mc);
      this.network = new NetworkFeatureImpl(mc);
   }

   public PlayerFeature player() {
      return this.player;
   }

   public WorldFeature world() {
      return this.world;
   }

   public EntityFeature entity() {
      return this.entity;
   }

   public RenderFeature render() {
      return this.render;
   }

   public NetworkFeature network() {
      return this.network;
   }
}
