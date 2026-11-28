package org.vexclient.ui.components.inputs;

import java.util.function.IntConsumer;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

public class OptionList extends Element {
   private static final int ITEM_HEIGHT = 30;
   private static final int PADDING = 4;
   private static final int MAX_VISIBLE = 8;
   private static final int CHECK = 14;
   private final String[] options;
   private final int selected;
   private final IntConsumer onPick;
   private int first;
   private double pendingScroll = (double)0.0F;
   private int hovered = -1;

   public OptionList(String[] options, int selected, int width, IntConsumer onPick) {
      this.options = options;
      this.selected = selected;
      this.onPick = onPick;
      this.width = width;
      this.height = Math.min(options.length, 8) * 30 + 8;
      this.first = this.clampFirst(selected - 4 + 1);
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.getPopupBg(), Theme.withAlpha(0.14F, Theme.FOREGROUND.value));
      int visible = Math.min(this.options.length, 8);
      this.hovered = this.getIndexAt(ctx.mouseX, ctx.mouseY);

      for(int row = 0; row < visible; ++row) {
         int index = this.first + row;
         int y = 4 + row * 30;
         boolean isSelected = index == this.selected;
         if (index == this.hovered) {
            renderScope.drawRoundedRectangle(4, y, this.width - 8, 30, Theme.WIDGET_RADIUS.value - 3, Theme.withAlpha(0.07F, Theme.FOREGROUND.value));
         }

         int textWidth = this.width - 8 - 12 - 14 - 10;
         String text = Fonts.ellipsize(this.options[index], Theme.FONT.value, 0.68F, textWidth);
         renderScope.drawText(0.68F, text, 14, y + Field.textY(30, 0.68F), Theme.FONT.value, isSelected ? Theme.ACCENT.value : Theme.FOREGROUND.value);
         if (isSelected) {
            renderScope.drawTexture(Textures.ICON_CHECK, this.width - 4 - 10 - 14, y + 8, 0.0F, 0.0F, 14, 14, Theme.ACCENT.value);
         }
      }

      if (this.options.length > 8) {
         int track = this.height - 8;
         int thumb = Math.max(16, track * 8 / this.options.length);
         int thumbY = 4 + (track - thumb) * this.first / (this.options.length - 8);
         renderScope.drawRoundedRectangle(this.width - 4, thumbY, 2, thumb, 1, Theme.withAlpha(0.3F, Theme.FOREGROUND.value));
      }

   }

   public void click(int mouseX, int mouseY) {
      int index = this.getIndexAt(mouseX, mouseY);
      if (index >= 0) {
         playClickSound();
         this.onPick.accept(index);
      }

   }

   public void scroll(int mouseX, int mouseY, double horizontalAmount, double verticalAmount) {
      this.pendingScroll -= verticalAmount;
      int whole = (int)this.pendingScroll;
      this.pendingScroll -= (double)whole;
      this.first = this.clampFirst(this.first + whole);
   }

   public int getHovered() {
      return this.hovered;
   }

   private int getIndexAt(int mouseX, int mouseY) {
      if (mouseX >= 4 && mouseX <= this.width - 4 && mouseY >= 4 && mouseY < this.height - 4) {
         int index = this.first + (mouseY - 4) / 30;
         return index < this.options.length ? index : -1;
      } else {
         return -1;
      }
   }

   private int clampFirst(int value) {
      return Math.max(0, Math.min(value, this.options.length - Math.min(this.options.length, 8)));
   }
}
