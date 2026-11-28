package org.vexclient.ui.elements;

import java.util.List;
import java.util.function.Consumer;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class ChipGroup extends Element {
   private static final int HEIGHT = 28;
   private static final int PADDING = 14;
   private static final int GAP = 8;
   private static final float TEXT_SCALE = 0.62F;
   private final List<String> options;
   private final Consumer<String> onSelect;
   private String selected;

   public ChipGroup(List<String> options, String selected, Consumer<String> onSelect) {
      this.options = options;
      this.selected = selected;
      this.onSelect = onSelect;
      this.height = 28;
      this.width = this.chipX(options.size()) - 8;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      int font = Theme.FONT.value;
      int textY = (28 - (int)((float)Fonts.getHeight() * 0.62F)) / 2;

      for(int i = 0; i < this.options.size(); ++i) {
         String option = (String)this.options.get(i);
         int x = this.chipX(i);
         int w = chipWidth(option);
         boolean active = option.equals(this.selected);
         boolean hovered = ctx.isHovering(x, 0, w, 28);
         if (active) {
            renderScope.drawRoundedRectangle(x, 0, w, 28, 14, Theme.ACCENT.value);
         } else {
            renderScope.drawRoundedRectangle(x, 0, w, 28, 14, 1, Theme.withAlpha(0.05F, Theme.FOREGROUND.value), hovered ? Theme.withAlpha(0.25F, Theme.FOREGROUND.value) : Theme.getBorder());
         }

         renderScope.drawText(0.62F, option, x + 14, textY, font, active ? Theme.ACCENT_FG.value : Theme.PRIMARY_FG.value);
      }

   }

   public void click(int mouseX, int mouseY) {
      for(int i = 0; i < this.options.size(); ++i) {
         String option = (String)this.options.get(i);
         int x = this.chipX(i);
         if (mouseX >= x && mouseX <= x + chipWidth(option)) {
            if (!option.equals(this.selected)) {
               this.selected = option;
               playClickSound();
               this.onSelect.accept(option);
            }

            return;
         }
      }

   }

   private int chipX(int index) {
      int x = 0;

      for(int i = 0; i < index; ++i) {
         x += chipWidth((String)this.options.get(i)) + 8;
      }

      return x;
   }

   private static int chipWidth(String option) {
      return (int)((float)Fonts.getWidth(option, Theme.FONT.value) * 0.62F) + 28;
   }
}
