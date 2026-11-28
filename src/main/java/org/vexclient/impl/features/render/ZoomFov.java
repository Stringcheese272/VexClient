package org.vexclient.impl.features.render;

import org.vexclient.mod.mods.FreelookMod;
import org.vexclient.mod.mods.ZoomMod;

public final class ZoomFov {
   private ZoomFov() {
   }

   public static float apply(float fov) {
      if (ZoomMod.shouldZoom()) {
         return fov / ZoomMod.getZoomLevel();
      } else {
         return FreelookMod.shouldZoomOut() ? fov / FreelookMod.getZoomLevel() : fov;
      }
   }
}
