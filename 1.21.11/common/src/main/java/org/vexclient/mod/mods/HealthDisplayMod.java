package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class HealthDisplayMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty displayMode = Property.select(0, "Health", "Hearts");
   private static final SelectProperty decimals = Property.select(0, "0", "1", "2");
   private static final BoolProperty showHeart = Property.bool(true);
   private static final ColorProperty heartColor = Property.color(0xFFE53935);
   private static final IdentifierRef HEART = IdentifierRef.ofVex("textures/gui/hud/heart.svg");
   private static final int HEART_SIZE = 14;
   private static final int HEART_GAP = 4;
   private static final ModLayout layout = new ModLayout(40, 18);

   public HealthDisplayMod() {
      super((new ModSpec("Health Display", "health")).description("Displays your current health").version("v0.2.0").tags("HUD").requires(Providers.feature::player), enabled.named("Enabled"), displayMode.named("Display mode").description("Show health points or hearts"), decimals.named("Decimals").description("Decimal places shown"), showHeart.named("Show heart").description("Show a heart before your health"), heartColor.named("Heart color").description("Color of the heart"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      float health = Providers.feature.player().getHealth();
      if (displayMode.value == 1) {
         health /= 2.0F;
      }

      this.renderHealth(health, scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderHealth(10.0F, scope);
   }

   private void renderHealth(float health, RenderScope scope) {
      String var10000;
      switch (decimals.value) {
         case 1 -> var10000 = "%.1f ";
         case 2 -> var10000 = "%.2f ";
         default -> var10000 = "%.0f ";
      }

      String fmt = var10000;
      String text = String.format(fmt, health);
      int textX = 0;
      if (showHeart.value) {
         // Centred on the first line of text.
         scope.drawTexture(HEART, 0, (Fonts.getHeight() - HEART_SIZE) / 2, 0.0F, 0.0F, HEART_SIZE, HEART_SIZE, heartColor.value);
         textX = HEART_SIZE + HEART_GAP;
      }

      scope.drawText(text, textX, 0, layout.font.value, layout.fgColor.value);
      layout.width = textX + Fonts.getWidth(text, layout.font.value);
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
