package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Shows the edges of chunks around you (Minecraft's F3+G view), with its own key to switch it. */
public class ChunkBordersMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   /** Default: none; F3+G still works too. */
   private static final KeybindingProperty key = Property.keybinding(-1);
   private static boolean showing = true;

   public ChunkBordersMod() {
      super((new ModSpec("Chunk Borders", "chunkborders")).description("Shows the edges of the chunks around you").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         key.named("Show / hide key").description("Switches the borders on and off while the mod is on"));
   }

   public void tick() {
      if (key.wasKeyPressed() && org.vexclient.impl.ui.Screens.current() == null) {
         showing = !showing;
      }
      set(showing);
   }

   private static void set(boolean on) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_BORDERS) != on) {
         mc.debugEntries.toggleStatus(DebugScreenEntries.CHUNK_BORDERS);
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      showing = true;
      if (!e) {
         set(false);
      }
   }
}
