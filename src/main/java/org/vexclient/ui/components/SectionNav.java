package org.vexclient.ui.components;

import java.util.List;
import java.util.function.IntConsumer;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Fonts;

public class SectionNav extends Element {
   private static final float HEADING_SCALE = 0.6F;
   private static final int HEADING_HEIGHT = 26;
   private static final int ITEM_HEIGHT = 40;
   private static final int ITEM_GAP = 4;
   private static final int ICON = 17;
   private static final float TEXT_SCALE = 0.7F;
   private final String heading;
   private final List<Item> items;
   private final int active;
   private final IntConsumer onSelect;

   public SectionNav(String heading, List<Item> items, int active, int width, IntConsumer onSelect) {
      this.heading = heading;
      this.items = items;
      this.active = active;
      this.onSelect = onSelect;
      this.width = width;
      this.height = 26 + items.size() * 44;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawText(0.6F, this.heading, 10, 0, Theme.FONT.value, Theme.getMutedFg());

      for(int i = 0; i < this.items.size(); ++i) {
         Item item = (Item)this.items.get(i);
         int y = this.getItemY(i);
         boolean selected = i == this.active;
         boolean hovered = ctx.isHovering(0, y, this.width, 40);
         if (selected || hovered) {
            renderScope.drawRoundedRectangle(0, y, this.width, 40, Theme.WIDGET_RADIUS.value, Theme.withAlpha(selected ? 0.08F : 0.04F, Theme.FOREGROUND.value));
         }

         renderScope.drawTexture(item.icon(), 12, y + 11, 0.0F, 0.0F, 17, 17, selected ? Theme.ACCENT.value : Theme.getMutedFg());
         String name = Fonts.ellipsize(item.name(), Theme.FONT.value, 0.7F, this.width - 12 - 17 - 10 - 8);
         renderScope.drawText(0.7F, name, 39, y + Field.textY(40, 0.7F), Theme.FONT.value, selected ? Theme.FOREGROUND.value : Theme.PRIMARY_FG.value);
      }

   }

   public void click(int mouseX, int mouseY) {
      for(int i = 0; i < this.items.size(); ++i) {
         int y = this.getItemY(i);
         if (mouseY >= y && mouseY <= y + 40) {
            if (i != this.active) {
               playClickSound();
               this.onSelect.accept(i);
            }

            return;
         }
      }

   }

   private int getItemY(int index) {
      return 26 + index * 44;
   }

   public static record Item(IdentifierRef icon, String name) {
   }
}
