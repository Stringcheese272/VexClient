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

public class FpsMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(60, Fonts.getHeight());

   public FpsMod() {
      super((new ModSpec("FPS Display", "fps")).description("Displays current FPS").version("v0.2.0").tags("HUD").requires(Providers.feature::render), enabled.named("Enabled"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      this.renderFps(Providers.feature.render().getFps(), scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderFps(369, scope);
   }

   private void renderFps(int fps, RenderScope scope) {
      String text = fps + " FPS";
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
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
