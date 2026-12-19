package org.vexclient.platform.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.vexclient.core.VexClient;

/**
 * NeoForge starts VexClient here (client only). Mods are created before the game exists, so only key
 * bindings and network channels are registered now; the rest starts on the game thread at client setup.
 */
@Mod(value = "vexclient", dist = Dist.CLIENT)
public class NeoForgeEntry {
   public NeoForgeEntry(IEventBus modBus) {
      NeoForgePlatform.attach(modBus);
      VexClient.registerEarly();
      modBus.addListener(FMLClientSetupEvent.class, e -> e.enqueueWork(() -> new VexClient().onInitialize()));
   }
}
