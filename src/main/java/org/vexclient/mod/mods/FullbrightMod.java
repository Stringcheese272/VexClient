package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

public class FullbrightMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty brightness = Property.integer(100).range(0, 1000, 10);

   public FullbrightMod() {
      super((new ModSpec("Fullbright", "fullbright")).description("Allows you to see in the dark").tags("Visuals").version("v0.2.0"), enabled.named("Enabled"), brightness.named("Brightness %").description("How bright the world gets"));
   }

   public static boolean shouldOverrideBrightness() {
      return enabled.value;
   }

   public static float getBrightnessValue() {
      return (float)brightness.value / 10.0F;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
