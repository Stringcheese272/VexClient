package org.vexclient.mod.mods;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** The drop key has to be pressed twice: the first press only asks, the second drops. */
public class DropConfirmMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final long WINDOW_MS = 2000L;
   private static boolean armed;
   private static boolean released;
   private static long armedAt;
   private static int armedSlot = -1;

   public DropConfirmMod() {
      super((new ModSpec("Drop Confirm", "dropconfirm")).description("Press your drop key twice to drop an item").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"));
   }

   /** Called when the drop key wants to throw the held item: true lets it drop. */
   public static boolean allowDrop() {
      if (!enabled.value || VexClient.client.player == null) {
         return true;
      }
      if (VexClient.client.player.getMainHandItem().isEmpty()) {
         armed = false;
         return true;
      }
      long now = System.currentTimeMillis();
      int slot = VexClient.client.player.getInventory().getSelectedSlot();
      boolean live = armed && slot == armedSlot && now - armedAt <= WINDOW_MS;
      if (live && released) {
         armed = false;
         return true;
      }
      if (live) {
         // Still holding the key from the first press: key repeat must not count as the second press.
         return false;
      }
      armed = true;
      released = false;
      armedAt = now;
      armedSlot = slot;
      Component msg = Component.literal("Press ").withStyle(ChatFormatting.GRAY)
         .append(VexClient.client.options.keyDrop.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" again to drop").withStyle(ChatFormatting.GRAY));
      VexClient.client.player.displayClientMessage(msg, true);
      return false;
   }

   public void tick() {
      if (!VexClient.client.options.keyDrop.isDown()) {
         released = true;
      }
      if (armed && System.currentTimeMillis() - armedAt > WINDOW_MS) {
         armed = false;
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      armed = false;
   }
}
