package org.vexclient.ui.elements;

import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class Button extends Element {
   public static final int HEIGHT = 40;
   private static final float TEXT_SCALE = 0.72F;
   private final String text;
   private final Runnable onClick;

   public Button(String text, Runnable onClick) {
      this.text = text;
      this.onClick = onClick;
      this.width = (int)((float)Fonts.getWidth(text, Theme.FONT.value) * 0.72F) + 48;
      this.height = 40;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean hovered = ctx.isHovering();
      drawSurface(renderScope, this.width, this.height, hovered);
      int textX = (this.width - (int)((float)Fonts.getWidth(this.text, Theme.FONT.value) * 0.72F)) / 2;
      renderScope.drawText(0.72F, this.text, textX, Field.textY(this.height, 0.72F), Theme.FONT.value, hovered ? Theme.FOREGROUND.value : Theme.PRIMARY_FG.value);
   }

   static void drawSurface(RenderScope renderScope, int width, int height, boolean hovered) {
      renderScope.drawGlassRectangle(0, 0, width, height, Theme.WIDGET_RADIUS.value, Config.widgetBlur.value, 1, hovered ? Theme.PRIMARY.value : Theme.getPanelBg(), Theme.withAlpha(hovered ? 0.25F : 0.1F, Theme.FOREGROUND.value));
   }

   public void click(int mouseX, int mouseY) {
      if (this.onClick != null) {
         playClickSound();
         this.onClick.run();
      }

   }
}
