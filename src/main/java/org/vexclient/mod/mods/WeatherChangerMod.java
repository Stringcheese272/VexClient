package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.biome.Biome;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Shows the weather you pick instead of the world's real weather. Only you see it. */
public class WeatherChangerMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty weather = Property.select(0, "Clear", "Rain", "Thunder", "Snow");
   private static final FloatProperty intensity = Property.floatProp(1.0F).range(0.1F, 1.0F, 0.05F);
   private static final BoolProperty everywhere = Property.bool(true);

   public WeatherChangerMod() {
      super((new ModSpec("Weather Changer", "weatherchanger")).description("Pick the weather you see; only on your screen").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         weather.named("Weather").description("The weather to show"),
         intensity.named("Intensity").description("How heavy the rain or snow is"),
         everywhere.named("Every biome").description("Rain and snow fall in deserts and other dry biomes too"));
   }

   private static boolean active() {
      return enabled.value && Minecraft.getInstance().level != null;
   }

   /** Whether rain or snow is picked, so No Particles leaves it showing. */
   public static boolean showsPrecipitation() {
      return active() && weather.value != 0;
   }

   /** The rain level to use, or a negative number to keep the real one. */
   public static float rainLevel() {
      if (!active()) {
         return -1.0F;
      }
      return weather.value == 0 ? 0.0F : intensity.value;
   }

   /** The thunder level to use, or a negative number to keep the real one. */
   public static float thunderLevel() {
      if (!active()) {
         return -1.0F;
      }
      return weather.value == 2 ? intensity.value : 0.0F;
   }

   /**
    * The precipitation to draw at a spot, or null to keep the biome's own. Only for the render
    * thread, so the singleplayer server's real weather is never touched.
    */
   public static Biome.Precipitation precipitation(Biome.Precipitation real) {
      if (!active() || weather.value == 0 || !Minecraft.getInstance().isSameThread()) {
         return null;
      }
      if (real == Biome.Precipitation.NONE && !everywhere.value) {
         return null;
      }
      return weather.value == 3 ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
