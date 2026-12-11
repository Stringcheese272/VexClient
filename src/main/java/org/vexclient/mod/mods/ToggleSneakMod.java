package org.vexclient.mod.mods;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/**
 * Toggle Sneak/Sprint: tap your sneak or sprint key once to keep sneaking or sprinting, tap it again to
 * stop. Shows what's on in a small HUD line.
 */
public class ToggleSneakMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty toggleSneak = Property.bool(true);
   private static final BoolProperty toggleSprint = Property.bool(true);
   private static final BoolProperty showStatus = Property.bool(true);
   private static final ModLayout layout = new ModLayout(130, 18);
   private static boolean sneaking;
   private static boolean sprinting;
   /** Whether we were holding the keys down last tick, so they can be let go once when turned off. */
   private static boolean heldSneak;
   private static boolean heldSprint;

   static {
      // At the start of the tick, before the player reads its keys for this tick's movement.
      ClientTickEvents.START_CLIENT_TICK.register(mc -> update(mc));
   }

   public ToggleSneakMod() {
      super((new ModSpec("Toggle Sneak/Sprint", "togglesneak")).description("Tap sneak or sprint once to keep doing it").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"),
         toggleSneak.named("Toggle sneak").description("Tap your sneak key to start or stop sneaking"),
         toggleSprint.named("Toggle sprint").description("Tap your sprint key to start or stop sprinting"),
         showStatus.named("Show status").description("Show [Sneaking] or [Sprinting] on your HUD"),
         layout.prop());
   }

   private static void update(Minecraft mc) {
      if (mc.player == null) {
         sneaking = false;
         sprinting = false;
      }
      boolean sneakOn = enabled.value && toggleSneak.value;
      boolean sprintOn = enabled.value && toggleSprint.value;
      heldSneak = drive(mc.options.keyShift, sneakOn, heldSneak, true);
      heldSprint = drive(mc.options.keySprint, sprintOn, heldSprint, false);
   }

   /** Taps flip the state; the key is held down while the state is on. Returns whether we hold it. */
   private static boolean drive(KeyMapping key, boolean on, boolean held, boolean sneak) {
      if (!on) {
         if (held) {
            key.setDown(false);
         }
         return false;
      }
      while (key.consumeClick()) {
         if (sneak) {
            sneaking = !sneaking;
         } else {
            sprinting = !sprinting;
         }
      }
      boolean state = sneak ? sneaking : sprinting;
      key.setDown(state);
      return state;
   }

   public void renderHud(RenderScope scope) {
      String text = !showStatus.value ? "" : sneaking && toggleSneak.value ? "[Sneaking (Toggled)]" : sprinting && toggleSprint.value ? "[Sprinting (Toggled)]" : "";
      this.draw(scope, text);
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, "[Sprinting (Toggled)]");
   }

   private void draw(RenderScope scope, String text) {
      if (text.isEmpty()) {
         layout.width = 0;
         layout.height = 0;
         return;
      }
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
      layout.height = 18;
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e) {
         sneaking = false;
         sprinting = false;
      }
   }
}
