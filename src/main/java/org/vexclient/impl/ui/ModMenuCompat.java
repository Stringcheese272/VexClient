package org.vexclient.impl.ui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import org.vexclient.core.VexClient;

/** Opens Mod Menu's mod list when Mod Menu is installed. Uses reflection so VexClient doesn't depend on it. */
public final class ModMenuCompat {
   private static final String SCREEN = "com.terraformersmc.modmenu.gui.ModsScreen";

   private ModMenuCompat() {
   }

   public static boolean isInstalled() {
      return FabricLoader.getInstance().isModLoaded("modmenu");
   }

   public static void open(Screen parent) {
      try {
         Screen screen = (Screen)Class.forName(SCREEN).getConstructor(Screen.class).newInstance(parent);
         Screens.set(screen);
      } catch (ReflectiveOperationException | LinkageError e) {
         VexClient.LOGGER.error("Couldn't open Mod Menu", e);
      }
   }
}
