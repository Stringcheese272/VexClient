package org.vexclient.mod.mods;

import java.util.Locale;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.impl.features.CombatTracker;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.HudText;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

public class ReachMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(100, 18);

   public ReachMod() {
      super((new ModSpec("Reach Display", "reach")).description("Shows how far away your last hit landed").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      double reach = CombatTracker.reach();
      HudText.line(scope, layout, reach < 0 ? "-- blocks" : String.format(Locale.ROOT, "%.2f blocks", reach));
   }

   public void renderDummy(RenderScope scope) {
      HudText.line(scope, layout, "3.00 blocks");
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
