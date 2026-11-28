package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.feature.PlayerFeature;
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

public class SpeedometerMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty axis = Property.select(1, "Absolute", "Horizontal", "Vertical");
   private static final SelectProperty unitText = Property.select(0, "None", "Blocks/s", "blocks/s", "b/s");
   private static final BoolProperty showLabel = Property.bool(true);
   private static final ModLayout layout = new ModLayout(40, 18);
   private double cachedSpeed;

   public SpeedometerMod() {
      super((new ModSpec("Speedometer", "speed")).description("Displays your current movement speed").version("v0.2.0").tags("HUD").requires(Providers.feature::player), enabled.named("Enabled"), axis.named("Speed type").description("All movement, only horizontal or only vertical"), unitText.named("Unit text").description("Unit shown after the speed"), showLabel.named("Show speed label").description("Show “Speed:” before the value"), layout.prop());
      this.cachedSpeed = (double)0.0F;
   }

   public void renderHud(RenderScope scope) {
      PlayerFeature player = Providers.feature.player();
      PlayerFeature.Velocity v = player.getVelocity();
      boolean onGround = player.isOnGround();
      double effectiveY = onGround ? (double)0.0F : v.y;
      double var10001;
      switch (axis.value) {
         case 0 -> var10001 = Math.sqrt(v.x * v.x + effectiveY * effectiveY + v.z * v.z);
         case 2 -> var10001 = Math.abs(effectiveY);
         default -> var10001 = Math.sqrt(v.x * v.x + v.z * v.z);
      }

      this.cachedSpeed = var10001;
      this.renderSpeed(this.cachedSpeed * (double)20.0F, scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderSpeed(2.71, scope);
   }

   private void renderSpeed(double bps, RenderScope scope) {
      String text = String.format("%.2f ", bps);
      String var10001;
      switch (unitText.value) {
         case 1 -> var10001 = "Blocks/s";
         case 2 -> var10001 = "blocks/s";
         case 3 -> var10001 = "b/s";
         default -> var10001 = "";
      }

      text = text + var10001;
      if (showLabel.value) {
         text = "Speed: " + text;
      }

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
