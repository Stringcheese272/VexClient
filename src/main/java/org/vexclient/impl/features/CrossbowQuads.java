package org.vexclient.impl.features;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/**
 * Crossbow Tweaks: copies of an item's faces that use the charge color's tint slot, so the
 * crossbow is colored by whatever renders it. Each face is copied once and reused.
 */
public final class CrossbowQuads {
   private static final Map<Object, Object> CACHE = new IdentityHashMap<>();

   private CrossbowQuads() {
   }

   public static List<?> retint(List<?> quads) {
      if (quads == null || quads.isEmpty()) {
         return quads;
      }
      List<BakedQuad> out = new ArrayList<>(quads.size());
      for (Object quad : quads) {
         out.add(copy((BakedQuad)quad));
      }
      return out;
   }

   /** The tinted copy of a face, made once per face of the model. */
   private static BakedQuad copy(BakedQuad quad) {
      Object cached = CACHE.get(quad);
      if (cached == null) {
         if (CACHE.size() > 4096) {
            CACHE.clear();
         }
         cached = retint(quad);
         CACHE.put(quad, cached);
      }
      return (BakedQuad)cached;
   }

   private static BakedQuad retint(BakedQuad quad) {
      // Every face: crossbows have no real tints of their own.
      return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), CrossbowTweaksMod.TINT_SLOT, quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission());
   }
}
