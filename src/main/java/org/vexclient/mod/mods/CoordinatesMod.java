package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class CoordinatesMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty displayMethod = Property.select(0, "Flat", "Flat annotated", "Newline", "Newline annotated");
   private static final ModLayout layout = new ModLayout(40, 18);

   public CoordinatesMod() {
      super((new ModSpec("Coordinates", "coords")).description("Displays your current coordinates").version("v0.2.0").tags("HUD").requires(Providers.feature::player), enabled.named("Enabled"), displayMethod.named("Display Method").description("One line or one per axis, with or without labels"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      this.renderCoords(Providers.feature.player().getX(), Providers.feature.player().getY(), Providers.feature.player().getZ(), scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderCoords(532, 69, 253, scope);
   }

   private void renderCoords(int x, int y, int z, RenderScope scope) {
      String var10000;
      switch (displayMethod.value) {
         case 1 -> var10000 = "X: %d Y: %d Z: %d";
         case 2 -> var10000 = "%d\n%d\n%d";
         case 3 -> var10000 = "X: %d\nY: %d\nZ: %d";
         default -> var10000 = "%d %d %d";
      }

      String fmt = var10000;
      String text = String.format(fmt, x, y, z);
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
