package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** A stopwatch on your HUD: one key starts and pauses it, another resets it. */
public class StopwatchMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   /** Default: Numpad 0 starts and pauses, Numpad . resets. */
   private static final KeybindingProperty startKey = Property.keybinding(320);
   private static final KeybindingProperty resetKey = Property.keybinding(330);
   private static final BoolProperty showLabel = Property.bool(true);
   private static final ModLayout layout = new ModLayout(90, 18);
   /** Time counted before the current run. */
   private static long banked;
   /** When the current run started, or 0 while paused. */
   private static long runningSince;

   public StopwatchMod() {
      super((new ModSpec("Stopwatch", "stopwatch")).description("A stopwatch you start and pause with a key").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         startKey.named("Start / pause key").description("Starts the stopwatch, or pauses it while it runs"),
         resetKey.named("Reset key").description("Sets the stopwatch back to zero"),
         showLabel.named("Show label").description("Show \"Stopwatch:\" before the time"),
         layout.prop());
   }

   public void tick() {
      // Keys typed into chat or a menu don't count.
      boolean free = org.vexclient.impl.ui.Screens.current() == null;
      if (startKey.wasKeyPressed() && free) {
         long now = System.currentTimeMillis();
         if (runningSince == 0L) {
            runningSince = now;
         } else {
            banked += now - runningSince;
            runningSince = 0L;
         }
      }
      if (resetKey.wasKeyPressed() && free) {
         banked = 0L;
         runningSince = 0L;
      }
   }

   private static long elapsed() {
      return banked + (runningSince == 0L ? 0L : System.currentTimeMillis() - runningSince);
   }

   public void renderHud(RenderScope scope) {
      this.draw(scope, elapsed());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 83_450L);
   }

   private void draw(RenderScope scope, long millis) {
      long hundredths = millis / 10L % 100L;
      String text = (showLabel.value ? "Stopwatch: " : "") + PlaytimeMod.format(millis) + String.format(".%02d", hundredths);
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
         banked = 0L;
         runningSince = 0L;
      }
   }
}
