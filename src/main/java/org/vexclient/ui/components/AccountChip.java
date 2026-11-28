package org.vexclient.ui.components;

import org.vexclient.client.ServiceClient;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Fonts;

public class AccountChip extends Element {
   public static final int HEIGHT = 32;
   private static final int HEAD = 18;
   private static final int PADDING = 7;
   private static final int GAP = 8;
   private static final int DOT = 6;
   private static final float NAME_SCALE = 0.55F;
   private static final int CONNECTED = -8400472;
   private final String name;

   public AccountChip() {
      String username = Providers.vex.getClient().getUsername();
      this.name = username != null ? username : "Player";
      this.height = 32;
      this.width = 33 + (int)((float)Fonts.getWidth(this.name, Theme.FONT.value) * 0.55F) + 8 + 6 + 8 + 2;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawGlassRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, Config.widgetBlur.value, 1, Theme.getPanelBg(), Theme.getBorder());
      IdentifierRef skin = Providers.vex.getPlayerSkin();
      int headY = (this.height - 18) / 2;
      renderScope.drawTexture(skin, 7, headY, 8.0F, 8.0F, 18, 18, 8, 8, 64, 64);
      renderScope.drawTexture(skin, 7, headY, 40.0F, 8.0F, 18, 18, 8, 8, 64, 64);
      int nameX = 33;
      renderScope.drawText(0.55F, this.name, nameX, Field.textY(this.height, 0.55F), Theme.FONT.value, Theme.FOREGROUND.value);
      int dotX = nameX + (int)((float)Fonts.getWidth(this.name, Theme.FONT.value) * 0.55F) + 8;
      renderScope.drawRoundedRectangle(dotX, (this.height - 6) / 2, 6, 6, 3, ServiceClient.isConnected() ? -8400472 : Theme.withAlpha(0.3F, Theme.FOREGROUND.value));
   }
}
