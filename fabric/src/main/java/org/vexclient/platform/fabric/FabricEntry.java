package org.vexclient.platform.fabric;

import net.fabricmc.api.ModInitializer;
import org.vexclient.core.VexClient;

/** Fabric (and Quilt) start VexClient here. */
public class FabricEntry implements ModInitializer {
   @Override
   public void onInitialize() {
      new VexClient().onInitialize();
   }
}
