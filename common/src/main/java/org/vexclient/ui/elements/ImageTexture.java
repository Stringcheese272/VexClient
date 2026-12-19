package org.vexclient.ui.elements;

import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.game.MinecraftClientRef;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.SvgTexture;

public class ImageTexture extends Element {
   IdentifierRef sprite;

   public ImageTexture(IdentifierRef sprite) {
      this.sprite = sprite;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      if (this.sprite.toString().endsWith(".svg")) {
         MinecraftClientRef client = Providers.vex.getClient();
         int renderWidth = this.width * client.getWindow().getFramebufferWidth() / client.getWindow().getWindowWidth();
         int renderHeight = this.height * client.getWindow().getFramebufferHeight() / client.getWindow().getWindowHeight();
         // Looked up every frame (cheap): the baked texture may be freed and re-baked later.
         IdentifierRef pngId = SvgTexture.getSvg(this.sprite, renderWidth * 2, renderHeight * 2);
         if (pngId != null) {
            renderScope.drawTexture(pngId, 0, 0, 0.0F, 0.0F, this.width, this.height);
         }
         return;
      }

      renderScope.drawTexture(this.sprite, 0, 0, 0.0F, 0.0F, this.width, this.height);
   }
}
