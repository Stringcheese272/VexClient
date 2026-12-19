package org.vexclient.ui.components;

import org.vexclient.mod.HudMod;
import org.vexclient.mod.ModLayout;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class HudModPreview extends Element {
   HudMod feature;

   public HudModPreview(HudMod feature) {
      this.feature = feature;
   }

   public void render(RenderScope scope, ElementContext ctx) {
      draw(scope, this.feature);
   }

   public static void draw(RenderScope scope, HudMod mod) {
      ModLayout layout = mod.getDimensions();
      if (layout.renderBackground) {
         scope.drawRoundedRectangle(0, 0, layout.width, layout.height, layout.radius.value, layout.bgColor.value);
      }

      mod.renderDummy(scope);
   }
}
