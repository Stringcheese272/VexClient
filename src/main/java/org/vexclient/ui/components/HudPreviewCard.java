package org.vexclient.ui.components;

import org.vexclient.config.Theme;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.ModLayout;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class HudPreviewCard extends Element {
   private static final int PADDING = 16;
   private static final int TITLE_HEIGHT = 24;
   private static final float TITLE_SCALE = 0.6F;
   private final HudMod mod;
   private final HudModPreview preview;

   public HudPreviewCard(HudMod mod) {
      this.mod = mod;
      this.preview = new HudModPreview(mod);
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value + 4, 1, Theme.withAlpha(0.72F, Theme.PRIMARY.value), Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
      renderScope.drawText(0.6F, "PREVIEW", 16, 16, Theme.FONT.value, Theme.getMutedFg());
      ModLayout layout = this.mod.getDimensions();
      if (layout.width > 0 && layout.height > 0) {
         int areaWidth = this.width - 32;
         int areaHeight = this.height - 32 - 24;
         float scale = Math.min(layout.scale.value * 2.0F, Math.min((float)areaWidth / (float)layout.width, (float)areaHeight / (float)layout.height));
         float x = 16.0F + ((float)areaWidth - (float)layout.width * scale) / 2.0F;
         float y = 40.0F + ((float)areaHeight - (float)layout.height * scale) / 2.0F;
         renderScope.getMatrixStack().push();
         renderScope.getMatrixStack().translate(x, y);
         renderScope.getMatrixStack().scale(scale, scale);
         this.preview.render(renderScope, ctx);
         if (this.mod instanceof org.vexclient.mod.VanillaHudMod vanilla) {
            vanilla.renderPreview(renderScope);
         }
         renderScope.getMatrixStack().pop();
      }
   }
}
