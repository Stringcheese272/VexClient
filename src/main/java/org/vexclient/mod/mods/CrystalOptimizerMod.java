package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Crystal Optimizer: an end crystal you break disappears on your screen straight away instead of
 * when the server gets round to it, so on higher ping you can place the next one sooner. The hit
 * and the placement are still sent to the server as normal; nothing is done for you. Servers can
 * switch it off for their players (see {@link org.vexclient.impl.features.CrystalOptimizer}).
 */
public class CrystalOptimizerMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty keepRender = Property.bool(false);

   public CrystalOptimizerMod() {
      super((new ModSpec("Crystal Optimizer", "crystaloptimizer")).description("Broken end crystals vanish right away, so you can place the next one sooner").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"),
         keepRender.named("Keep render").description("Keep showing a crystal you broke until the server removes it (you can still place through it)"));
   }

   public static boolean isOn() {
      return enabled.value;
   }

   public static boolean keepRender() {
      return keepRender.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
