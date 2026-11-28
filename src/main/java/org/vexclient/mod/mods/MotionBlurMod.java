package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

public class MotionBlurMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty strength = Property.integer(50).range(10, 90, 5).unit("%");

   public MotionBlurMod() {
      super((new ModSpec("Motion Blur", "motionblur")).description("Blurs the world as you move and turn").tags("Visuals").version("v0.1.0"), enabled.named("Enabled"), strength.named("Strength").description("How long the blur trail lasts"));
   }

   public static boolean isActive() {
      return enabled.value;
   }

   /** How much of the previous frames stays in each new frame, from 0.1 to 0.9. */
   public static int getStrength() {
      return strength.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
