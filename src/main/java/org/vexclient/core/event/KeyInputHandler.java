package org.vexclient.core.event;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import org.vexclient.common.provider.Providers;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.screens.ShiftMenu;

public class KeyInputHandler {
   private static final Identifier KEY_CATEGORY = Identifier.fromNamespaceAndPath("vexclient", "key.category.vexclient");
   private static final String MAIN_MENU_KEY_ID = "key.vexclient.main_menu";
   private static final int DEFAULT_MENU_KEY = 344;
   private static KeyMapping mainMenuKeyBinding;

   public static void register() {
      mainMenuKeyBinding = KeyMappingHelper.registerKeyMapping(new KeyMapping(MAIN_MENU_KEY_ID, DEFAULT_MENU_KEY, Category.register(KEY_CATEGORY)));
      ClientTickEvents.END_CLIENT_TICK.register((ClientTickEvents.EndTick)(client) -> {
         if (mainMenuKeyBinding.consumeClick()) {
            Providers.vex.getClient().setScreen((VexScreen)(new ShiftMenu()));
         }
      });
   }
}
