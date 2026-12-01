package org.vexclient.ui.components;

import org.vexclient.client.ServiceClient;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

/** Your skin's head and whether you're connected to VexClient (green dot); no name shown. */
public class AccountChip extends Element {
   public static final int HEIGHT = 32;
   private static final int HEAD = 18;
   private static final int PADDING = 7;
   private static final int GAP = 8;
   private static final int DOT = 6;
   private static final int CONNECTED = -8400472;

   public AccountChip() {
      this.height = HEIGHT;
      this.width = PADDING + HEAD + GAP + DOT + PADDING + 2;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawGlassRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, Config.widgetBlur.value, 1, Theme.getPanelBg(), Theme.getBorder());
      IdentifierRef skin = Providers.vex.getPlayerSkin();
      int headY = (this.height - HEAD) / 2;
      renderScope.drawTexture(skin, PADDING, headY, 8.0F, 8.0F, HEAD, HEAD, 8, 8, 64, 64);
      renderScope.drawTexture(skin, PADDING, headY, 40.0F, 8.0F, HEAD, HEAD, 8, 8, 64, 64);
      int dotX = PADDING + HEAD + GAP;
      renderScope.drawRoundedRectangle(dotX, (this.height - DOT) / 2, DOT, DOT, DOT / 2, ServiceClient.isConnected() ? CONNECTED : Theme.withAlpha(0.3F, Theme.FOREGROUND.value));
   }
}
