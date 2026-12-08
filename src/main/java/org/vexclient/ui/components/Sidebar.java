package org.vexclient.ui.components;

import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;
import org.vexclient.ui.screens.ClientSettings;
import org.vexclient.ui.screens.ModMenu;

public class Sidebar extends Element {
   public static final int HEIGHT = 56;
   public static final int WIDTH = 60;
   public static final int MODS = 0;
   public static final int SETTINGS = 1;
   public static final int MUSIC = 2;
   public static final int PROFILES = 3;
   public static final int CLIPS = 4;
   public static final int COSMETICS = 5;
   private static final int ICON = 16;
   private static final int TAB_HEIGHT = 32;
   private static final int TAB_PADDING = 12;
   private static final int ICON_GAP = 7;
   private static final int TAB_GAP = 4;
   private static final int CLOSE = 30;
   private static final float TEXT_SCALE = 0.6F;
   private final Item[] items;
   private final int active;
   private final Runnable onClose;
   private final int[] widths;

   public Sidebar(int active, Runnable onClose) {
      this.items = new Item[]{
         new Item("Mods", Textures.ICON_MODULES, () -> Providers.vex.getClient().setScreen((VexScreen)(new ModMenu()))),
         new Item("Settings", Textures.ICON_SETTINGS, () -> Providers.vex.getClient().setScreen((VexScreen)(new ClientSettings()))),
         new Item("Music", Textures.ICON_MUSIC, () -> Providers.vex.getClient().setScreen((VexScreen)(new org.vexclient.ui.screens.MusicScreen()))),
         new Item("Profiles", Textures.ICON_PROFILES, () -> Providers.vex.getClient().setScreen((VexScreen)org.vexclient.ui.screens.ProfilesScreen.open())),
         new Item("Clips", Textures.ICON_CLIPS, () -> Providers.vex.getClient().setScreen((VexScreen)org.vexclient.ui.screens.ClipsScreen.open())),
         new Item("Locker", Textures.ICON_COSMETICS, () -> Providers.vex.getClient().setScreen((VexScreen)org.vexclient.ui.screens.CosmeticsScreen.open()))
      };
      this.active = active;
      this.onClose = onClose;
      this.height = HEIGHT;
      this.widths = new int[this.items.length];
      for(int i = 0; i < this.items.length; ++i) {
         this.widths[i] = this.tabWidth(this.items[i].label());
      }   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      this.layout();
      renderScope.drawTopRoundedRectangle(1, 1, this.width - 2, HEIGHT - 1, Theme.BG_RADIUS.value, Theme.withAlpha(0.04F, Theme.FOREGROUND.value));
      renderScope.drawRectangle(1, HEIGHT - 1, this.width - 2, 1, Theme.getBorder());
      int logoY = (HEIGHT - 32) / 2;
      renderScope.drawTexture(Textures.logo(), 16, logoY, 0.0F, 0.0F, 32, 32);
      if (!this.compact()) {
         renderScope.drawTexture(Textures.LOGO_TEXT, 58, (HEIGHT - 10) / 2, 0.0F, 0.0F, 98, 10);
      }
      int tabX = this.tabStart();

      for(int i = 0; i < this.items.length; ++i) {
         Item item = this.items[i];
         boolean selected = i == this.active;
         boolean hovered = ctx.isHovering(tabX, (HEIGHT - TAB_HEIGHT) / 2, this.widths[i], TAB_HEIGHT);
         if (selected) {
            renderScope.drawRoundedRectangle(tabX, (HEIGHT - TAB_HEIGHT) / 2, this.widths[i], TAB_HEIGHT, Theme.WIDGET_RADIUS.value, Theme.ACCENT.value);
         } else if (hovered) {
            renderScope.drawRoundedRectangle(tabX, (HEIGHT - TAB_HEIGHT) / 2, this.widths[i], TAB_HEIGHT, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.08F, Theme.FOREGROUND.value));
         }

         int color = selected ? Theme.ACCENT_FG.value : (hovered ? Theme.FOREGROUND.value : Theme.PRIMARY_FG.value);
         renderScope.drawTexture(item.icon(), tabX + TAB_PADDING, (HEIGHT - ICON) / 2, 0.0F, 0.0F, ICON, ICON, selected ? Theme.ACCENT_FG.value : Theme.getMutedFg());
         renderScope.drawText(TEXT_SCALE, item.label(), tabX + TAB_PADDING + ICON + ICON_GAP, Field.textY(TAB_HEIGHT, TEXT_SCALE) + (HEIGHT - TAB_HEIGHT) / 2, Theme.FONT.value, color);
         tabX += this.widths[i] + TAB_GAP;
      }

      int closeX = this.width - 14 - CLOSE;
      int closeY = (HEIGHT - CLOSE) / 2;
      boolean closeHovered = ctx.isHovering(closeX, closeY, CLOSE, CLOSE);
      renderScope.drawRoundedRectangle(closeX, closeY, CLOSE, CLOSE, Theme.WIDGET_RADIUS.value, Theme.withAlpha(closeHovered ? 0.12F : 0.06F, Theme.FOREGROUND.value));
      renderScope.drawTexture(Textures.ICON_CLOSE, closeX + (CLOSE - ICON) / 2, closeY + (CLOSE - ICON) / 2, 0.0F, 0.0F, ICON, ICON, closeHovered ? Theme.FOREGROUND.value : Theme.withAlpha(0.8F, Theme.FOREGROUND.value));

      AccountChip account = new AccountChip();
      renderScope.getMatrixStack().push();
      renderScope.getMatrixStack().translate((float)(closeX - 8 - account.width), (float)((HEIGHT - AccountChip.HEIGHT) / 2));
      account.render(renderScope, ctx);
      renderScope.getMatrixStack().pop();
   }

   public void click(int mouseX, int mouseY) {
      this.layout();
      int tabX = this.tabStart();
      for(int i = 0; i < this.items.length; ++i) {
         if (mouseX >= tabX && mouseX <= tabX + this.widths[i] && mouseY >= (HEIGHT - TAB_HEIGHT) / 2 && mouseY <= (HEIGHT + TAB_HEIGHT) / 2) {
            if (i != this.active) {
               playClickSound();
               this.items[i].onClick().run();
            }

            return;
         }
         tabX += this.widths[i] + TAB_GAP;
      }

      int closeX = this.width - 14 - CLOSE;
      if (mouseX >= closeX && mouseX <= closeX + CLOSE && mouseY >= (HEIGHT - CLOSE) / 2 && mouseY <= (HEIGHT + CLOSE) / 2) {
         playClickSound();
         this.onClose.run();
      }
   }

   private int tabWidth(String label) {
      return TAB_PADDING * 2 + ICON + ICON_GAP + (int)((float)Fonts.getWidth(label, Theme.FONT.value) * TEXT_SCALE);
   }

   private boolean compact() {
      return this.width < 760;
   }

   private int tabStart() {
      return this.compact() ? 58 : 178;
   }

   private void layout() {
      boolean compact = this.compact();
      for(int i = 0; i < this.items.length; ++i) {
         this.widths[i] = compact ? TAB_PADDING * 2 + ICON : this.tabWidth(this.items[i].label());
      }
   }

   private static record Item(String label, IdentifierRef icon, Runnable onClick) {
   }
}
