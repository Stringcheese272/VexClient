package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Stretched resolution, only inside Minecraft: the world is drawn as if the screen were 4:3 (or another
 * shape) and stretched to fill the window, so players and blocks look wider. Your monitor's resolution
 * and the HUD aren't touched.
 */
public class StretchResMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty ratio = Property.select(0, "4:3", "5:4", "3:2", "16:10", "1:1", "Custom");
   private static final float[] RATIOS = {4F / 3F, 5F / 4F, 3F / 2F, 16F / 10F, 1F};
   private static final IntProperty customWidth = Property.integer(1440).range(320, 7680);
   private static final IntProperty customHeight = Property.integer(1080).range(240, 4320);

   public StretchResMod() {
      super((new ModSpec("Stretch Res", "stretchres")).description("Stretched resolution, only in Minecraft (not your monitor)").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         ratio.named("Stretch from").description("The screen shape the game is drawn at before it's stretched to your window"),
         customWidth.named("Custom width").description("Width of the custom resolution"),
         customHeight.named("Custom height").description("Height of the custom resolution"));
   }

   /** The aspect ratio (width / height) the world should be drawn at, given the window's real one. */
   public static float aspect(float real) {
      if (!enabled.value || Minecraft.getInstance().level == null) {
         return real;
      }
      return ratio.value < RATIOS.length ? RATIOS[ratio.value] : (float)customWidth.value / (float)customHeight.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
