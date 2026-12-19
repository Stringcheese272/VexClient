package org.vexclient.platform.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.vexclient.core.VexClient;

/**
 * Forge starts VexClient here. Mods are created before the game exists, so only key bindings and network
 * channels are registered now; the rest starts on the game thread at client setup.
 */
@Mod("vexclient")
public class ForgeEntry {
   public ForgeEntry(FMLJavaModLoadingContext context) {
      var bus = context.getModBusGroup();
      ForgePlatform.attach(bus);
      VexClient.registerEarly();
      FMLClientSetupEvent.getBus(bus).addListener(e -> e.enqueueWork(() -> new VexClient().onInitialize()));
   }
}
