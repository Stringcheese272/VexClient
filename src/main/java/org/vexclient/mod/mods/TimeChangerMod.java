package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Shows the time of day you pick instead of the world's real time. Only you see it. */
public class TimeChangerMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   /** Hour on a 24-hour clock: 0 is midnight, 12 is noon. */
   private static final FloatProperty hour = Property.floatProp(12.0F).range(0.0F, 23.75F, 0.25F).unit("h");
   private static final BoolProperty cycle = Property.bool(false);
   private static final FloatProperty cycleSpeed = Property.floatProp(1.0F).range(0.1F, 60.0F, 0.1F).unit("x");

   private static long cycleStart = System.nanoTime();

   public TimeChangerMod() {
      super((new ModSpec("Time Changer", "timechanger")).description("Pick the time of day you see; only on your screen").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         hour.named("Time").description("Time of day, in hours: 0 is midnight, 6 sunrise, 12 noon, 18 sunset"),
         cycle.named("Day cycle").description("Let the day run on from the time you picked"),
         cycleSpeed.named("Cycle speed").description("How fast the day runs, compared to normal"));
   }

   /** The time within the day (0 to 23999 ticks) to show, or -1 to keep the real one. */
   public static long dayTicks() {
      if (!enabled.value || Minecraft.getInstance().level == null) {
         return -1L;
      }
      // Minecraft's day starts at 6:00.
      double ticks = (hour.value - 6.0F) * 1000.0;
      if (cycle.value) {
         ticks += (System.nanoTime() - cycleStart) / 1.0E9 * 20.0 * cycleSpeed.value;
      } else {
         cycleStart = System.nanoTime();
      }
      return Math.floorMod((long)ticks, 24000L);
   }

   /** Swaps the time within the day of a total tick count, keeping its day (and so the moon phase). */
   public static long apply(long total) {
      long day = dayTicks();
      return day < 0L ? total : total - Math.floorMod(total, 24000L) + day;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
