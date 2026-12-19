package org.vexclient.core;

import net.minecraft.client.Minecraft;
import org.vexclient.client.ServiceClient;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.Config;
import org.vexclient.config.ConfigManager;
import org.vexclient.impl.provider.FeatureProviderFabric;
import org.vexclient.impl.provider.GLFWProviderImpl;
import org.vexclient.impl.provider.RefConstructorImpl;
import org.vexclient.impl.provider.VexProviderImpl;
import org.vexclient.impl.ui.VexScreenFabric;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModManager;
import org.vexclient.core.event.KeyInputHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Started by each loader's entry point (see the fabric/, neoforge/ and forge/ folders). */
public class VexClient {
   public static final String MOD_ID = "vexclient";
   public static final Logger LOGGER = LoggerFactory.getLogger("vexclient");
   public static Minecraft client;
   private static boolean registered;

   /**
    * Key bindings, network channels and texture names. NeoForge and Forge only take these while mods are being created,
    * before the game itself exists, so their entry points call this first; on Fabric it runs from onInitialize.
    */
   public static void registerEarly() {
      if (registered) {
         return;
      }
      registered = true;
      // Names for textures and text: Forge draws VexClient's loading screen before onInitialize runs.
      Providers.refConstructor = new RefConstructorImpl();
      org.vexclient.impl.features.CrystalOptimizer.init();
      org.vexclient.impl.features.SaturationSync.init();
      KeyInputHandler.register();
   }

   public void onInitialize() {
      LOGGER.info("Initializing VexClient");
      client = Minecraft.getInstance();
      Providers.vex = new VexProviderImpl();
      Providers.GLFW = new GLFWProviderImpl();
      Providers.feature = new FeatureProviderFabric(client);
      registerEarly();
      Config.init();
      ModManager.init();
      client.execute(() -> VexScreenFabric.preload(client));
      org.vexclient.platform.Platform.get().onClientStopping(ConfigManager::save);
      org.vexclient.platform.Platform.get().onItemTooltip(org.vexclient.mod.mods.SaturationMod::addTooltip);
      org.vexclient.platform.Platform.get().onClientTick(false, client -> {
         org.vexclient.ui.resources.ShapeCache.tick();
         org.vexclient.mod.mods.SaturationMod.flashTick();
         org.vexclient.ui.resources.Fonts.tick();
         org.vexclient.ui.resources.TextBaker.tick();
         org.vexclient.impl.ui.WindowIcon.update();
         org.vexclient.impl.features.DiscordPresence.update();
         org.vexclient.mod.mods.TotemPopsMod.update();
         org.vexclient.mod.mods.InventoryResizeMod.update();
         org.vexclient.mod.mods.ClearGlassMod.update();
         org.vexclient.mod.mods.ClearWaterMod.update();
         org.vexclient.impl.features.TextureTweaks.update();
         org.vexclient.clips.Clips.tick();
         for(Mod m : ModManager.ENABLED_MODS) {
            m.tick();
         }

      });
      org.vexclient.impl.cosmetics.CosmeticAssets.start();
      ServiceClient.initialize();
   }
}
