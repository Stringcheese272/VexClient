package org.vexclient.ui.elements;

import org.vexclient.config.Theme;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public final class Field {
   public static final int HEIGHT = 32;
   public static final float TEXT_SCALE = 0.68F;

   private Field() {
   }

   public static void drawBox(RenderScope renderScope, int width, int height, boolean hovered, boolean focused) {
      int border = focused ? Theme.withAlpha(0.6F, Theme.ACCENT.value) : (hovered ? Theme.withAlpha(0.25F, Theme.FOREGROUND.value) : Theme.withAlpha(0.1F, Theme.FOREGROUND.value));
      renderScope.drawRoundedRectangle(0, 0, width, height, Theme.WIDGET_RADIUS.value, 1, Theme.withAlpha(0.06F, Theme.FOREGROUND.value), border);
   }

   public static int textY(int height, float scale) {
      return (height - (int)((float)Fonts.getHeight() * scale)) / 2;
   }

   public static void drawCenteredText(RenderScope renderScope, String text, int width, int height, int font, int color) {
      int x = (width - (int)((float)Fonts.getWidth(text, font) * 0.68F)) / 2;
      renderScope.drawText(0.68F, text, x, textY(height, 0.68F), font, color);
   }
}
