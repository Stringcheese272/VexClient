package org.vexclient.core;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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

public class VexClient implements ModInitializer {
   public static final String MOD_ID = "vexclient";
   public static final Logger LOGGER = LoggerFactory.getLogger("vexclient");
   public static Minecraft client;

   public void onInitialize() {
      LOGGER.info("Initializing VexClient");
      client = Minecraft.getInstance();
      Providers.vex = new VexProviderImpl();
      Providers.refConstructor = new RefConstructorImpl();
      Providers.GLFW = new GLFWProviderImpl();
      Providers.feature = new FeatureProviderFabric(client);
      org.vexclient.impl.features.CrystalOptimizer.init();
      Config.init();
      ModManager.init();
      client.execute(() -> VexScreenFabric.preload(client));
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientLifecycleEvents.ClientStopping)(_o) -> ConfigManager.save());
      net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> org.vexclient.mod.mods.SaturationMod.addTooltip(stack, flag, lines));
      org.vexclient.impl.features.SaturationSync.init();
      ClientTickEvents.END_CLIENT_TICK.register((ClientTickEvents.EndTick)(client) -> {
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
      KeyInputHandler.register();
      org.vexclient.impl.cosmetics.CosmeticAssets.start();
      ServiceClient.initialize();
   }
}
