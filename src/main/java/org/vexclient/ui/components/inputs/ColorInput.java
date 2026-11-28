package org.vexclient.ui.components.inputs;

import org.vexclient.config.Theme;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.Popup;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;

public class ColorInput extends Element {
   private static final int SWATCH = 20;
   private static final int PICKER_GAP = 8;
   public ColorProperty prop;
   private int originX;
   private int originY;

   public ColorInput(ColorProperty prop) {
      this.prop = prop;
      this.width = 116;
      this.height = 32;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      this.originX = ctx.originX;
      this.originY = ctx.originY;
      Field.drawBox(renderScope, this.width, this.height, ctx.isHovering(), Popup.isOpenFor(this));
      int swatchInset = (this.height - 20) / 2;
      renderScope.drawRoundedRectangle(swatchInset, swatchInset, 20, 20, 5, 1, this.prop.value, Theme.withAlpha(0.3F, Theme.FOREGROUND.value));
      renderScope.drawText(0.68F, toHex(this.prop.value), swatchInset + 20 + 8, Field.textY(this.height, 0.68F), Theme.FONT.value, Theme.FOREGROUND.value);
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      ColorPicker picker = new ColorPicker(this.prop);
      Popup.open(this, picker, this.originX - 8 - picker.width, this.originY + (this.height - picker.height) / 2);
   }

   private static String toHex(int color) {
      int alpha = color >>> 24 & 255;
      return alpha == 255 ? String.format("#%06X", color & 16777215) : String.format("#%08X", color);
   }
}
