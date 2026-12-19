package org.vexclient.ui.components;

import org.vexclient.config.Theme;
import org.vexclient.mod.Mod;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class ModHeader extends Element {
   public static final int HEIGHT = 60;
   private static final int ICON = 30;
   private static final int TEXT_X = 76;
   private static final float NAME_SCALE = 1.2F;
   private static final float DESCRIPTION_SCALE = 0.7F;
   private static final int CHIP_HEIGHT = 22;
   private static final int CHIP_PADDING = 8;
   private static final int CHIP_GAP = 6;
   private static final float CHIP_SCALE = 0.58F;
   private final Mod mod;

   public ModHeader(Mod mod, int width) {
      this.mod = mod;
      this.width = width;
      this.height = 60;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean enabled = this.mod.isEnabled();
      renderScope.drawRoundedRectangle(0, 0, 60, 60, Theme.WIDGET_RADIUS.value + 4, enabled ? Theme.withAlpha(0.18F, Theme.ACCENT.value) : Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
      renderScope.drawTexture(this.mod.getIconTexture(), 15, 15, 0.0F, 0.0F, 30, 30, Theme.PRIMARY_FG.value);
      int nameHeight = (int)((float)Fonts.getHeight() * 1.2F);
      int nameY = 4;
      renderScope.drawText(1.2F, this.mod.getName(), 76, nameY, Theme.FONT.value, Theme.FOREGROUND.value);
      int chipX = 76 + (int)((float)Fonts.getWidth(this.mod.getName(), Theme.FONT.value) * 1.2F) + 12;
      int chipY = nameY + (nameHeight - 22) / 2;
      for(String tag : this.mod.getTags()) {
         chipX = this.drawChip(renderScope, tag, chipX, chipY, true) + 6;
      }

      if (this.mod.getDescription() != null) {
         String description = Fonts.ellipsize(this.mod.getDescription(), Theme.getBodyFont(), 0.7F, this.width - 76);
         renderScope.drawText(0.7F, description, 76, nameY + nameHeight + 8, Theme.getBodyFont(), Theme.getMutedFg());
      }

   }

   private int drawChip(RenderScope renderScope, String text, int x, int y, boolean outlined) {
      int width = 16 + (int)((float)Fonts.getWidth(text, Theme.FONT.value) * 0.58F);
      if (x + width > this.width) {
         return x;
      } else {
         if (outlined) {
            renderScope.drawRoundedBorder(x, y, width, 22, 6, 1, Theme.withAlpha(0.14F, Theme.FOREGROUND.value));
         } else {
            renderScope.drawRoundedRectangle(x, y, width, 22, 6, Theme.withAlpha(0.07F, Theme.FOREGROUND.value));
         }

         int textY = y + (22 - (int)((float)Fonts.getHeight() * 0.58F)) / 2;
         renderScope.drawText(0.58F, text, x + 8, textY, Theme.FONT.value, outlined ? Theme.PRIMARY_FG.value : Theme.getMutedFg());
         return x + width;
      }
   }
}
