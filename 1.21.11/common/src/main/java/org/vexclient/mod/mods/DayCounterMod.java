package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class DayCounterMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(40, 18);

   public DayCounterMod() {
      super((new ModSpec("Day Counter", "day")).description("Displays the number of in-game days elapsed").version("v0.2.0").tags("HUD").requires(Providers.feature::world), enabled.named("Enabled"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      this.renderDay(Providers.feature.world().getDay(), scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderDay(271L, scope);
   }

   private void renderDay(long day, RenderScope scope) {
      String text = "Day: " + day;
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
      layout.height = 18 * text.split("\n").length;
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
