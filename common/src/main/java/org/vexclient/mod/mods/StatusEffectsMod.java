package org.vexclient.mod.mods;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.SpriteRef;
import org.vexclient.common.ref.game.EffectRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

public class StatusEffectsMod extends Mod implements HudMod {
   public static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(60, 0);
   private static final BoolProperty hideVanilla = Property.bool(true);

   public StatusEffectsMod() {
      super((new ModSpec("Status Effects", "effect")).description("Displays active status effects").version("v0.2.0").tags("HUD").requires(Providers.feature::player), enabled.named("Enabled"), hideVanilla.named("Hide vanilla icons").description("Hide Minecraft's own effect icons in the top right while this HUD is on"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      this.renderEffects(scope, Providers.feature.player().getActiveEffects());
   }

   public void renderDummy(RenderScope scope) {
      this.renderEffects(scope, Providers.feature.player().getDummyEffects());
   }

   private void renderEffects(RenderScope scope, List<? extends EffectRef> effects) {
      int row = 0;

      for(EffectRef effect : effects) {
         if (effect.shouldShowIcon()) {
            SpriteRef sprite = effect.getIcon();
            if (sprite == null) {
               scope.drawTexture(effect.getIconId(), 0, 18 * row, 0.0F, 0.0F, 16, 16);
            } else {
               scope.drawSpriteStretched(sprite, 0, 18 * row, 16, 16);
            }

            scope.drawText(0.5F, durationString(effect), 18, 18 * row + 3, layout.font.value, -1);
            ++row;
         }
      }

      layout.height = 18 * row;
   }

   private static String durationString(EffectRef effect) {
      if (effect.isInfinite()) {
         return effect.getInfiniteText();
      } else {
         int totalSeconds = effect.getDurationSeconds();
         if (totalSeconds >= 3600) {
            return totalSeconds / 3600 + "h";
         } else {
            return totalSeconds >= 60 ? String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60) : totalSeconds + "s";
         }
      }
   }

   /** Whether Minecraft's own top-right effect icons should be hidden. */
   public static boolean hidesVanilla() {
      return enabled.value && hideVanilla.value;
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
