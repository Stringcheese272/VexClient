package org.vexclient.mod;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;
import org.vexclient.common.provider.Providers;

/**
 * Favorite mods, starred in the mod menu and pinned to the top of every tab.
 * Stored in vex_favorites.json next to the settings file.
 */
public final class Favorites {
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static final Set<String> FAVORITES = new LinkedHashSet<>();
   private static File file;

   private Favorites() {
   }

   private static void load() {
      if (file != null) {
         return;
      }
      file = new File(Providers.vex.getClient().getRunDirectory(), "vex_favorites.json");
      if (file.exists()) {
         try {
            for (String id : MAPPER.readValue(file, String[].class)) {
               FAVORITES.add(id);
            }
         } catch (Exception e) {
            Providers.vex.logError("Could not read " + file.getName(), e);
         }
      }
   }

   public static boolean isFavorite(Mod mod) {
      load();
      return FAVORITES.contains(mod.getId());
   }

   /** Stars or unstars a mod. */
   public static void toggle(Mod mod) {
      load();
      if (!FAVORITES.remove(mod.getId())) {
         FAVORITES.add(mod.getId());
      }
      try {
         MAPPER.writeValue(file, FAVORITES.toArray(new String[0]));
      } catch (Exception e) {
         Providers.vex.logError("Could not write " + file.getName(), e);
      }
   }
}
