package org.vexclient.ui.components;

import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.elements.Panel;
import org.vexclient.ui.resources.Textures;
import org.vexclient.ui.screens.ClientSettings;
import org.vexclient.ui.screens.ModMenu;

public class Sidebar extends Element {
   public static final int WIDTH = 60;
   public static final int MODS = 0;
   public static final int SETTINGS = 1;
   public static final int MUSIC = 2;
   public static final int PROFILES = 3;
   private static final int LOGO = 32;
   private static final int BUTTON = 44;
   private static final int ICON = 22;
   private static final int GAP = 8;
   private static final int PADDING = 12;
   private final Item[] items;
   private final int active;
   private final Runnable onClose;

   public Sidebar(int active, Runnable onClose) {
      this.items = new Item[]{new Item(Textures.ICON_MODULES, () -> Providers.vex.getClient().setScreen((VexScreen)(new ModMenu()))), new Item(Textures.ICON_SETTINGS, () -> Providers.vex.getClient().setScreen((VexScreen)(new ClientSettings()))), new Item(Textures.ICON_MUSIC, () -> Providers.vex.getClient().setScreen((VexScreen)(new org.vexclient.ui.screens.MusicScreen()))), new Item(Textures.ICON_PROFILES, () -> Providers.vex.getClient().setScreen((VexScreen)org.vexclient.ui.screens.ProfilesScreen.open()))};
      this.width = 60;
      this.height = 350;
      this.active = active;
      this.onClose = onClose;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      Panel.drawBackground(renderScope, this.width, this.height);
      renderScope.drawTexture(Textures.LOGO, (this.width - 32) / 2, 12, 0.0F, 0.0F, 32, 32);
      int x = this.getButtonX();

      for(int i = 0; i < this.items.length; ++i) {
         int y = this.getItemY(i);
         boolean selected = i == this.active;
         boolean hovered = ctx.isHovering(x, y, 44, 44);
         if (selected) {
            renderScope.drawRoundedRectangle(x, y, 44, 44, Theme.WIDGET_RADIUS.value, Theme.ACCENT.value);
         } else if (hovered) {
            renderScope.drawRoundedRectangle(x, y, 44, 44, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.08F, Theme.FOREGROUND.value));
         }

         drawIcon(renderScope, this.items[i].icon(), x, y, selected ? Theme.ACCENT_FG.value : (hovered ? Theme.FOREGROUND.value : Theme.withAlpha(0.8F, Theme.FOREGROUND.value)));
      }

      int closeY = this.getCloseY();
      boolean closeHovered = ctx.isHovering(x, closeY, 44, 44);
      renderScope.drawRoundedRectangle(x, closeY, 44, 44, Theme.WIDGET_RADIUS.value, Theme.withAlpha(closeHovered ? 0.12F : 0.06F, Theme.FOREGROUND.value));
      drawIcon(renderScope, Textures.ICON_CLOSE, x, closeY, closeHovered ? Theme.FOREGROUND.value : Theme.withAlpha(0.8F, Theme.FOREGROUND.value));
   }

   public void click(int mouseX, int mouseY) {
      int x = this.getButtonX();
      if (mouseX >= x && mouseX <= x + 44) {
         for(int i = 0; i < this.items.length; ++i) {
            int y = this.getItemY(i);
            if (mouseY >= y && mouseY <= y + 44) {
               playClickSound();
               this.items[i].onClick().run();
               return;
            }
         }

         if (mouseY >= this.getCloseY() && mouseY <= this.getCloseY() + 44) {
            playClickSound();
            this.onClose.run();
         }

      }
   }

   private static void drawIcon(RenderScope renderScope, IdentifierRef icon, int x, int y, int color) {
      int offset = 11;
      renderScope.drawTexture(icon, x + offset, y + offset, 0.0F, 0.0F, 22, 22, color);
   }

   private int getButtonX() {
      return (this.width - 44) / 2;
   }

   private int getItemY(int index) {
      return 58 + index * 52;
   }

   private int getCloseY() {
      return this.height - 12 - 44;
   }

   private static record Item(IdentifierRef icon, Runnable onClick) {
   }
}
