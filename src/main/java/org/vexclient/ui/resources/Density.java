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

   /** The density rounded up to the next quarter, between 1 and 6 (4K), so shapes and icons are baked close to 1:1. */
   public static float bake() {
      return Math.min(6.0F, Math.max(1.0F, (float)Math.ceil(value * 4.0F) / 4.0F));
   }
}
