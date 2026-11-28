package org.vexclient.ui.elements;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class ActionButton extends Element {
   private static final int HEIGHT = 34;
   private static final int PADDING = 12;
   private static final int ICON = 15;
   private static final int ICON_GAP = 7;
   private static final float TEXT_SCALE = 0.66F;
   private final IdentifierRef icon;
   private final String text;
   private final boolean outlined;
   private final Runnable onClick;

   public ActionButton(IdentifierRef icon, String text, boolean outlined, Runnable onClick) {
      this.icon = icon;
      this.text = text;
      this.outlined = outlined;
      this.onClick = onClick;
      this.height = 34;
      this.width = 46 + (int)((float)Fonts.getWidth(text, Theme.FONT.value) * 0.66F);
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean hovered = ctx.isHovering();
      if (this.outlined) {
         renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, hovered ? Theme.withAlpha(0.06F, Theme.FOREGROUND.value) : 0, Theme.withAlpha(hovered ? 0.25F : 0.12F, Theme.FOREGROUND.value));
      }

      int color = hovered ? Theme.FOREGROUND.value : (this.outlined ? Theme.PRIMARY_FG.value : Theme.getMutedFg());
      renderScope.drawTexture(this.icon, 12, (this.height - 15) / 2, 0.0F, 0.0F, 15, 15, color);
      renderScope.drawText(0.66F, this.text, 34, Field.textY(this.height, 0.66F), Theme.FONT.value, color);
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      this.onClick.run();
   }
}
