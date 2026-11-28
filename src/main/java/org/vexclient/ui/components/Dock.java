package org.vexclient.ui.components;

import java.util.List;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class Dock extends Element {
   public static final int HEIGHT = 40;
   private static final int PADDING = 5;
   private static final int ITEM = 30;
   private static final int ICON = 15;
   private static final int GAP = 3;
   private final List<Item> items;

   public Dock(List<Item> items) {
      this.items = items;
      this.height = 40;
      this.width = 10 + items.size() * 30 + (items.size() - 1) * 3;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawGlassRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value + 4, Config.widgetBlur.value, 1, Theme.getPanelBg(), Theme.withAlpha(0.1F, Theme.FOREGROUND.value));

      for(int i = 0; i < this.items.size(); ++i) {
         int x = getItemX(i);
         boolean hovered = ctx.isHovering(x, 5, 30, 30);
         if (hovered) {
            renderScope.drawRoundedRectangle(x, 5, 30, 30, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.08F, Theme.FOREGROUND.value));
         }

         int offset = 7;
         renderScope.drawTexture(((Item)this.items.get(i)).icon(), x + offset, 5 + offset, 0.0F, 0.0F, 15, 15, hovered ? Theme.ACCENT.value : Theme.PRIMARY_FG.value);
      }

   }

   public void click(int mouseX, int mouseY) {
      for(int i = 0; i < this.items.size(); ++i) {
         int x = getItemX(i);
         if (mouseX >= x && mouseX <= x + 30) {
            playClickSound();
            ((Item)this.items.get(i)).onClick().run();
            return;
         }
      }

   }

   private static int getItemX(int index) {
      return 5 + index * 33;
   }

   public static record Item(IdentifierRef icon, Runnable onClick) {
   }
}
