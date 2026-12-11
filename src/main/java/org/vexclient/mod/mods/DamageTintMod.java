package org.vexclient.mod.mods;

import net.minecraft.client.player.LocalPlayer;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

/** Tints the edges of your screen red as your health gets low, stronger the lower it goes. */
public class DamageTintMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final FloatProperty below = Property.floatProp(5.0F).range(1.0F, 10.0F, 0.5F).unit(" hearts");
   private static final FloatProperty strength = Property.floatProp(0.5F).range(0.1F, 1.0F, 0.05F);
   private static final ColorProperty color = Property.color(0xFFFF0000);

   public DamageTintMod() {
      super((new ModSpec("Damage Tint", "damagetint")).description("Your screen's edges turn red when your health is low").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         below.named("Start below").description("The tint starts when your health drops below this"),
         strength.named("Strength").description("How strong the tint gets at the lowest health"),
         color.named("Color").description("The tint's color"));
   }

   public void render(RenderScope scope) {
      LocalPlayer player = VexClient.client.player;
      if (player == null || player.isCreative() || player.isSpectator()) {
         return;
      }
      float health = player.getHealth() / 2.0F;
      float start = below.value;
      if (health >= start) {
         return;
      }
      float amount = Math.min(1.0F, (start - health) / start) * strength.value;
      int width = VexClient.client.getWindow().getGuiScaledWidth();
      int height = VexClient.client.getWindow().getGuiScaledHeight();
      int rgb = color.value & 0xFFFFFF;
      // A vignette from frames: dense at the edge, fading towards the middle.
      int steps = 12;
      int depth = Math.min(width, height) / 4;
      for (int i = 0; i < steps; ++i) {
         int inset = depth * i / steps;
         int band = Math.max(1, depth / steps);
         int alpha = (int)(255.0F * amount * (1.0F - (float)i / steps) * 0.35F);
         int c = alpha << 24 | rgb;
         scope.drawRectangle(inset, inset, width - inset * 2, band, c);
         scope.drawRectangle(inset, height - inset - band, width - inset * 2, band, c);
         scope.drawRectangle(inset, inset + band, band, height - (inset + band) * 2, c);
         scope.drawRectangle(width - inset - band, inset + band, band, height - (inset + band) * 2, c);
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
