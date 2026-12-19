package org.vexclient.ui.components.inputs;

import org.vexclient.config.Theme;
import org.vexclient.config.property.CurveProperty;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.Popup;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

public class Select extends Element {
   private static final int TEXT_X = 12;
   private static final int ARROW = 16;
   private static final int ARROW_INSET = 10;
   private final SelectProperty prop;
   private ElementContext lastContext;

   public Select(SelectProperty prop) {
      this.prop = prop;
      this.width = 200;
      this.height = 32;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      this.lastContext = ctx;
      boolean open = Popup.isOpenFor(this);
      Field.drawBox(renderScope, this.width, this.height, ctx.isHovering(), open);
      int textWidth = this.width - 12 - 10 - 16 - 8;
      String text = Fonts.ellipsize(this.prop.getSelection(), Theme.FONT.value, 0.68F, textWidth);
      renderScope.drawText(0.68F, text, 12, Field.textY(this.height, 0.68F), Theme.FONT.value, Theme.FOREGROUND.value);
      renderScope.drawTexture(Textures.ICON_CHEVRON_DOWN, this.width - 10 - 16, (this.height - 16) / 2, 0.0F, 0.0F, 16, 16, open ? Theme.ACCENT.value : Theme.getMutedFg());
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      OptionList list = new OptionList(this.prop.availableValues, this.prop.value, this.width, (index) -> {
         this.prop.setSelection(index);
         Popup.close();
      });
      if (this.prop instanceof CurveProperty) {
         CurveOptions options = new CurveOptions(list, this.prop.value);
         Popup.openBelow(this, options, this.lastContext, -options.getListX());
      } else {
         Popup.openBelow(this, list, this.lastContext);
      }

   }
}
