package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Sets your field of view past the usual limits, and can stop speed and sprinting from changing it. */
public class FovChangerMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty fov = Property.integer(90).range(30, 150);
   private static final BoolProperty dynamic = Property.bool(true);

   public FovChangerMod() {
      super((new ModSpec("FOV Changer", "fovchanger")).description("Set any field of view, and turn off speed FOV changes").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         fov.named("Field of view").description("Your field of view, in degrees"),
         dynamic.named("Speed changes FOV").description("Let sprinting, speed and slowness widen or narrow your view"));
   }

   /** The world's field of view with this mod: before zoom is applied. */
   public static float apply(float vanillaFov) {
      if (!enabled.value) {
         return vanillaFov;
      }
      if (!dynamic.value) {
         return fov.value;
      }
      // Keep the effects' share of the change: same ratio to the new setting as to the old one.
      int setting = VexClient.client.options.fov().get();
      return setting <= 0 ? vanillaFov : vanillaFov * fov.value / setting;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
