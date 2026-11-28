package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Changes how fast your hand swings (only how it looks; attacks are unchanged). */
public class SwingSpeedMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final FloatProperty speed = Property.floatProp(1.0F).range(0.25F, 3.0F, 0.05F).unit("×");
   private static final BoolProperty ignoreEffects = Property.bool(false);
   /** Vanilla swing length in ticks without Haste or Mining Fatigue. */
   private static final int VANILLA_SWING = 6;

   public SwingSpeedMod() {
      super((new ModSpec("Swing Speed", "swingspeed")).description("Change how fast your hand swings").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         speed.named("Speed").description("Higher is faster; 1× is normal"),
         ignoreEffects.named("Ignore Haste & Fatigue").description("Swing at the same speed whatever potion effects you have"));
   }

   /** Swing length in ticks for your own hand, given vanilla's length. */
   public static int swingDuration(int vanilla) {
      if (!enabled.value) {
         return vanilla;
      }
      int base = ignoreEffects.value ? VANILLA_SWING : vanilla;
      return Math.max(1, Math.round(base / speed.value));
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
