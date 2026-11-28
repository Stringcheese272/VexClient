package org.vexclient.ui;

import java.util.Objects;
import org.vexclient.ui.components.Sidebar;
import org.vexclient.ui.elements.ImageTexture;
import org.vexclient.ui.elements.Panel;
import org.vexclient.ui.resources.Textures;

public abstract class PanelScreen extends VexScreen {
   private static final int MAX_WIDTH = 900;
   private static final int MAX_HEIGHT = 580;
   private static final int MARGIN = 40;
   private static final int GAP = 12;
   protected static final int PADDING = 20;
   private static final int SCROLL_OVERHANG = 14;
   private final int sidebarItem;
   protected int panelX;
   protected int panelY;
   protected int panelWidth;
   protected int panelHeight;
   protected int contentX;
   protected int contentY;
   protected int contentWidth;
   protected int contentHeight;

   public PanelScreen(String title, int sidebarItem) {
      super(title);
      this.sidebarItem = sidebarItem;
   }

   public final void ui() {
      this.panelWidth = Math.min(900, this.width - 80 - 60 - 12);
      this.panelHeight = Math.min(580, this.height - 80);
      int left = (this.width - (72 + this.panelWidth)) / 2;
      this.panelX = left + 60 + 12;
      this.panelY = (this.height - this.panelHeight) / 2;
      this.contentX = this.panelX + 20;
      this.contentY = this.panelY + 20;
      this.contentWidth = this.panelWidth - 40;
      this.contentHeight = this.panelHeight - 40;
      int var10003 = this.sidebarItem;
      VexScreen.ScreenProvider var10004 = this.provider;
      Objects.requireNonNull(var10004);
      this.draw((new Sidebar(var10003, this::closeToHud)).dimensions(60, this.panelHeight).position(left, this.panelY));
      this.draw((new Panel()).dimensions(this.panelWidth, this.panelHeight).position(this.panelX, this.panelY));
      this.panel();
      this.draw((new ImageTexture(Textures.LOGO_TEXT_BIG)).dimensions(180, 18).position(this.width - 180 - 20, this.height - 18 - 20));
   }

   /** The sidebar's X: back to the HUD screen while in a world; otherwise just close. */
   private void closeToHud() {
      if (org.vexclient.common.provider.Providers.feature.world().hasWorld()) {
         org.vexclient.common.provider.Providers.vex.getClient().setScreen((VexScreen)(new org.vexclient.ui.screens.ShiftMenu()));
      } else {
         this.provider.close();
      }
   }

   protected abstract void panel();

   protected static int scrollWidth(int width) {
      return width + 14;
   }

   protected static int scrollContentWidth(int width) {
      return scrollWidth(width) - 19;
   }
}
