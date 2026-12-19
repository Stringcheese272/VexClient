package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

public class NoParticlesMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty hideWeather = Property.bool(true);

   public NoParticlesMod() {
      super((new ModSpec("No Particles", "particles")).description("Stops particles, rain and snow from appearing").tags("Visuals").version("v0.1.0"),
         enabled.named("Enabled"),
         hideWeather.named("Rain & snow").description("Hide falling rain and snow too"));
   }

   public static boolean isActive() {
      return enabled.value;
   }

   /** Whether falling rain and snow should not be drawn. */
   public static boolean hideWeather() {
      return enabled.value && hideWeather.value && !WeatherChangerMod.showsPrecipitation();
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
