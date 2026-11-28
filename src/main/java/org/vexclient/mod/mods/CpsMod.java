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

public class CpsMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showRight = Property.bool(true);
   private static final ModLayout layout = new ModLayout(100, 18);

   public CpsMod() {
      super((new ModSpec("CPS", "cps")).description("Shows your left and right clicks per second").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showRight.named("Show right click").description("Also show right clicks per second"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      this.draw(scope, CombatTracker.leftCps(), CombatTracker.rightCps());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 12, 4);
   }

   private void draw(RenderScope scope, int left, int right) {
      HudText.line(scope, layout, showRight.value ? left + " | " + right + " CPS" : left + " CPS");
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
