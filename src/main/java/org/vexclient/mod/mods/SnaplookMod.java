package org.vexclient.mod.mods;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Hold a key to look at yourself from the front (or behind); let go to go back to how you were looking. */
public class SnaplookMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   /** Default: the R key. */
   private static final KeybindingProperty key = Property.keybinding(82);
   private static final SelectProperty view = Property.select(0, "Front", "Behind");
   /** The view before the key was pressed, or null while not snapped. */
   private static CameraType before;

   public SnaplookMod() {
      super((new ModSpec("Snaplook", "snaplook")).description("Hold a key to look at yourself from the front").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"),
         key.named("Snaplook key").description("Hold it to snap the camera around"),
         view.named("View").description("See yourself from the front or from behind"));
   }

   public void tick() {
      Minecraft mc = VexClient.client;
      boolean holding = key.isKeyPressed() && org.vexclient.impl.ui.Screens.current() == null && mc.player != null;
      if (holding && before == null) {
         before = mc.options.getCameraType();
         mc.options.setCameraType(view.value == 0 ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
      } else if (!holding && before != null) {
         mc.options.setCameraType(before);
         before = null;
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e && before != null) {
         VexClient.client.options.setCameraType(before);
         before = null;
      }
   }
}
