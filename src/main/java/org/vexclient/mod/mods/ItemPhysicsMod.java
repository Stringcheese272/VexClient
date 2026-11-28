package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Dropped items lie flat on the ground instead of floating and spinning. */
public class ItemPhysicsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty pickupAnimation = Property.bool(true);
   private static final FloatProperty pickupSpeed = Property.floatProp(0.35F).range(0.15F, 1.0F, 0.05F).unit("s");

   public ItemPhysicsMod() {
      super((new ModSpec("Item Physics", "itemphysics")).description("Dropped items lie flat instead of floating and spinning").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         pickupAnimation.named("Pickup animation").description("Show items flying into your inventory when you pick them up"),
         pickupSpeed.named("Pickup time").description("How long a picked-up item takes to reach you"));
   }

   public static boolean isActive() {
      return enabled.value;
   }

   /** How many ticks a picked-up item takes to fly into the player. */
   public static int pickupTicks(int vanilla) {
      if (!enabled.value || !pickupAnimation.value) {
         return vanilla;
      }
      return Math.max(vanilla, Math.round(pickupSpeed.value * 20.0F));
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
