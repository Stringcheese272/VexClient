package org.vexclient.ui.elements;

import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class Divider extends Element {
   public Divider(int width) {
      this.width = width;
      this.height = 1;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawRectangle(0, 0, this.width, this.height, Theme.getBorder());
   }
}
