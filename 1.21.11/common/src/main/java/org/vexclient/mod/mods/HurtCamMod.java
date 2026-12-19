package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Stops the screen tilting and shaking when you take damage. */
public class HurtCamMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);

   public HurtCamMod() {
      super((new ModSpec("Hurt Cam", "hurtcam")).description("Stops your screen shaking when you get hit").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"));
   }

   /** Whether the hurt tilt should be skipped. */
   public static boolean removesShake() {
      return enabled.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
