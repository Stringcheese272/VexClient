package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

public class NoFogMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);

   public NoFogMod() {
      super((new ModSpec("No Fog", "nofog")).description("Stops fog from rendering").tags("Visuals").version("v0.2.0"), enabled.named("Enabled"));
   }

   public static boolean isActive() {
      return enabled.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
