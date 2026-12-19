package org.vexclient.ui.elements;

import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class Panel extends Element {
   public void render(RenderScope renderScope, ElementContext ctx) {
      drawBackground(renderScope, this.width, this.height);
   }

   public static void drawBackground(RenderScope renderScope, int width, int height) {
      renderScope.drawGlassRectangle(0, 0, width, height, Theme.BG_RADIUS.value, Config.menuBlur.value, 1, Theme.getPanelBg(), Theme.getBorder());
   }
}
