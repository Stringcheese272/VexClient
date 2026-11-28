package org.vexclient.ui.elements;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class IconButton extends Element {
   private static final float ICON_RATIO = 0.48F;
   private final IdentifierRef icon;
   private final Runnable onClick;

   public IconButton(IdentifierRef icon, Runnable onClick) {
      this.icon = icon;
      this.onClick = onClick;
      this.width = 40;
      this.height = 40;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean hovered = ctx.isHovering();
      Button.drawSurface(renderScope, this.width, this.height, hovered);
      int size = (int)((float)Math.min(this.width, this.height) * 0.48F);
      renderScope.drawTexture(this.icon, (this.width - size) / 2, (this.height - size) / 2, 0.0F, 0.0F, size, size, hovered ? Theme.ACCENT.value : Theme.PRIMARY_FG.value);
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      this.onClick.run();
   }
}
