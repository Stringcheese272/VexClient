package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Shows your own nametag (visible in third person) and can hide the dark box behind nametags. */
public class NametagsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty removeBackground = Property.bool(false);

   public NametagsMod() {
      super((new ModSpec("Nametags", "nametags")).description("Show your own nametag in third person").tags("Visuals").version("v0.3.0"),
         enabled.named("Enabled"),
         removeBackground.named("Remove background").description("Hide the dark box behind nametags"));
   }

   /** Whether your own nametag should be shown. */
   public static boolean showOwnNametag() {
      return enabled.value;
   }

   /** Whether nametags should be drawn without their background box. */
   public static boolean hideBackground() {
      return enabled.value && removeBackground.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
