package org.vexclient.ui.components;

import java.util.Map;
import org.vexclient.config.Theme;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.Property;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.components.inputs.ColorInput;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.resources.Fonts;

public final class ColorGrid {
   private static final int COLUMNS = 2;
   private static final int TILE_HEIGHT = 48;
   private static final int GAP = 8;
   private static final int INSET = 8;

   private ColorGrid() {
   }

   public static int draw(Scroll scroll, Map<String, Property> properties, int width, int y) {
      int tileWidth = (width - 8) / 2;
      int i = 0;

      for(Map.Entry<String, Property> entry : properties.entrySet()) {
         Object var9 = entry.getValue();
         if (var9 instanceof ColorProperty color) {
            int x = i % 2 * (tileWidth + 8);
            int tileY = y + i / 2 * 56;
            ColorInput input = new ColorInput(color);
            scroll.draw((new Tile(Property.shownName((String)entry.getKey(), color), tileWidth, input.width)).position(x, tileY));
            scroll.draw(input.position(x + tileWidth - 8 - input.width, tileY + (48 - input.height) / 2));
            ++i;
         }
      }

      int rows = (i + 2 - 1) / 2;
      return y + rows * 48 + Math.max(0, rows - 1) * 8;
   }

   private static class Tile extends Element {
      private static final float NAME_SCALE = 0.7F;
      private final String name;
      private final int inputWidth;

      Tile(String name, int width, int inputWidth) {
         this.name = name;
         this.inputWidth = inputWidth;
         this.width = width;
         this.height = 48;
      }

      public void render(RenderScope renderScope, ElementContext ctx) {
         renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.withAlpha(0.72F, Theme.PRIMARY.value), Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
         String text = Fonts.ellipsize(this.name, Theme.FONT.value, 0.7F, this.width - this.inputWidth - 16 - 12);
         int nameY = (this.height - (int)((float)Fonts.getHeight() * 0.7F)) / 2;
         renderScope.drawText(0.7F, text, 12, nameY, Theme.FONT.value, Theme.FOREGROUND.value);
      }
   }
}
