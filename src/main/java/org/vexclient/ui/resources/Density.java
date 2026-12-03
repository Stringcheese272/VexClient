package org.vexclient.ui.resources;

/**
 * How many real screen pixels one unit of the Vex menus covers right now (menu scale x Minecraft's
 * GUI scale). Icons and shapes are drawn at this resolution, so they're sharp at any GUI scale
 * instead of being stretched or squashed pixel art.
 */
public final class Density {
   private static volatile float value = 2.0F;

   private Density() {
   }

   public static void set(float density) {
      if (density > 0.0F && Float.isFinite(density)) {
         value = density;
      }
   }

   public static float get() {
      return value;
   }

   /** The density rounded up to the next half, between 1 and 4, so few sizes get baked. */
   public static float bake() {
      return Math.min(4.0F, Math.max(1.0F, (float)Math.ceil(value * 2.0F) / 2.0F));
   }
}
