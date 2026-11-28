package org.vexclient.mod;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;
import org.vexclient.common.provider.Providers;

/**
 * Remembers which HUDs have ever been turned on, so a HUD's first enable can start it at half size.
 * Stored in vex_hud_seen.json next to the settings file.
 */
public final class HudFirstUse {
   public static final float FIRST_SCALE = 0.5F;
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static final Set<String> SEEN = new LinkedHashSet<>();
   private static File file;

   private HudFirstUse() {
   }

   /** Loads the list and records every HUD that is already on (it has obviously been turned on before). */
   public static void init(Iterable<Mod> mods) {
      file = new File(Providers.vex.getClient().getRunDirectory(), "vex_hud_seen.json");
      if (file.exists()) {
         try {
            for (String id : MAPPER.readValue(file, String[].class)) {
               SEEN.add(id);
            }
         } catch (Exception e) {
            Providers.vex.logError("Couldn't read " + file.getName(), e);
         }
      }

      boolean changed = false;
      for (Mod mod : mods) {
         if (mod instanceof HudMod && mod.isEnabled()) {
            changed |= SEEN.add(mod.getId());
         }
      }
      if (changed || !file.exists()) {
         save();
      }
   }

   /** Called when a mod is turned on; the first time a HUD is turned on its size starts at 0.5. */
   public static void onEnabled(Mod mod) {
      if (mod instanceof HudMod hud && file != null && SEEN.add(mod.getId())) {
         hud.getDimensions().scale.value = FIRST_SCALE;
         // Minecraft's usual dark see-through text background (follows the Text Background Opacity option).
         hud.getDimensions().bgColor.value = net.minecraft.client.Minecraft.getInstance().options.getBackgroundColor(0.5F);
         hud.placeDefault(Providers.feature.render().getScaledWindowWidth(), Providers.feature.render().getScaledWindowHeight());
         save();
      }
   }

   private static void save() {
      try {
         MAPPER.writeValue(file, SEEN.toArray(new String[0]));
      } catch (Exception e) {
         Providers.vex.logError("Couldn't write " + file.getName(), e);
      }
   }
}
