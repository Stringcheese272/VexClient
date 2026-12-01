package org.vexclient.impl.features;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/**
 * Crossbow Tweaks (26.3): copies of an item's faces that use the charge color's tint slot, so the
 * crossbow is colored by whatever renders it. Each face is copied once and reused.
 */
public final class CrossbowQuads {
   private static final Map<Object, Object> CACHE = new IdentityHashMap<>();

   private CrossbowQuads() {
   }

   public static ItemQuads retint(ItemQuads quads) {
      if (quads == null || quads.isEmpty()) {
         return quads;
      }
      return new ItemQuads(retint(quads.all()), retint(quads.solid()), retint(quads.translucent()));
   }

   private static List<BakedQuad> retint(List<BakedQuad> quads) {
      List<BakedQuad> out = new ArrayList<>(quads.size());
      for (BakedQuad quad : quads) {
         out.add(copy(quad));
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
      // Every face, even ones with a tint index: crossbows have no real tints, and some versions
      // give plain faces a tint index with no color behind it.
      BakedQuad.MaterialInfo info = quad.materialInfo();
      BakedQuad.MaterialInfo tinted = new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(), info.itemGlintRenderType(), info.itemGlintSpecialRenderType(), CrossbowTweaksMod.TINT_SLOT, info.shadeDirectionOverride(), info.lightEmission());
      return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), tinted);
   }
}
