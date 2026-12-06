package org.vexclient.impl.cosmetics;

import java.util.Map;
import java.util.Set;

/**
 * The capes in this jar (assets/vexclient/textures/capes) and which of them are animated. An animated
 * cape has one image per frame (<id>_<n>.png); its frame count and speed match tools/cosmetics/capes.js.
 */
public final class VexCapes {
   private static final Set<String> CAPES = Set.of(
      "vexplus_gold", "vexplus_frost", "vexplus_midnight",
      "cape_pizza", "cape_rubber_duck", "cape_starry_night", "cape_aurora", "cape_disco_ball");

   /** id -> { frames, milliseconds per frame }. */
   private static final Map<String, int[]> ANIMATED = Map.of(
      "cape_rubber_duck", new int[]{12, 150},
      "cape_starry_night", new int[]{8, 220},
      "cape_aurora", new int[]{12, 140},
      "cape_disco_ball", new int[]{8, 160});

   private VexCapes() {
   }

   public static boolean has(String id) {
      return id != null && CAPES.contains(id);
   }

   /** The texture name (under textures/) of the cape's image right now: the current frame for animated ones. */
   public static String texture(String id) {
      int[] anim = ANIMATED.get(id);
      if (anim == null) {
         return "capes/" + id;
      }
      long frame = (System.currentTimeMillis() / anim[1]) % anim[0];
      return "capes/" + id + "_" + frame;
   }
}
