package org.vexclient.impl.ui;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** The glyph atlases of VexClient's own fonts, so GUI text drawn from them can use smooth filtering. */
public final class VexFontTextures {
   private static final Set<GpuTextureView> VIEWS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
   /** The last atlas asked about and the answer: this is asked for every glyph drawn, nearly always the same atlas. */
   private static volatile Last last;

   private record Last(GpuTextureView view, boolean vex) {
   }

   private VexFontTextures() {
   }

   public static void add(GpuTextureView view) {
      if (view != null) {
         VIEWS.add(view);
         last = null;
      }
   }

   public static boolean contains(GpuTextureView view) {
      if (view == null) {
         return false;
      }
      Last seen = last;
      if (seen != null && seen.view == view) {
         return seen.vex;
      }
      boolean vex = VIEWS.contains(view);
      last = new Last(view, vex);
      return vex;
   }
}
