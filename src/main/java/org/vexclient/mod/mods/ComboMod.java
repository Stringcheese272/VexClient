package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.impl.features.CombatTracker;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.HudText;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

public class ComboMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(100, 18);

   public ComboMod() {
      super((new ModSpec("Combo Counter", "combo")).description("Counts hits in a row; resets when you get hit").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         layout.prop());
   }

   public void tick() {
      CombatTracker.tick();
   }

   public void renderHud(RenderScope scope) {
      int combo = CombatTracker.combo();
      HudText.line(scope, layout, combo == 0 ? "No Combo" : combo + " Combo");
   }

   public void renderDummy(RenderScope scope) {
      HudText.line(scope, layout, "3 Combo");
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
