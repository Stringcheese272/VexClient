package org.vexclient.ui;

import org.vexclient.ui.components.Sidebar;
import org.vexclient.ui.elements.Panel;

public abstract class PanelScreen extends VexScreen {
   private static final int MAX_WIDTH = 900;
   private static final int MAX_HEIGHT = 580;
   private static final int MARGIN = 40;
   protected static final int PADDING = 20;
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
      int width = Math.min(this.maxPanelWidth(), this.width - this.panelMargin() * 2);
      int height = Math.min(MAX_HEIGHT + Sidebar.HEIGHT, this.height - MARGIN * 2);
      int x = (this.width - width) / 2;
      int y = (this.height - height) / 2;
      this.panelX = x;
      this.panelWidth = width;
      this.panelY = y + Sidebar.HEIGHT;
      this.panelHeight = height - Sidebar.HEIGHT;
      this.contentX = x + PADDING;
      this.contentY = this.panelY + PADDING;
      this.contentWidth = width - PADDING * 2;
      this.contentHeight = this.panelHeight - PADDING * 2;
      this.draw((new Panel()).dimensions(width, height).position(x, y));
      this.draw((new Sidebar(this.sidebarItem, this::closeToHud)).dimensions(width, Sidebar.HEIGHT).position(x, y));
      this.panel();
   }

   private void closeToHud() {
      if (org.vexclient.common.provider.Providers.feature.world().hasWorld()) {
         org.vexclient.common.provider.Providers.vex.getClient().setScreen((VexScreen)(new org.vexclient.ui.screens.ShiftMenu()));
      } else {
         this.provider.close();
      }
   }

   protected abstract void panel();

   /** How wide the panel may get (menu units). A screen with more to show can allow more. */
   protected int maxPanelWidth() {
      return MAX_WIDTH;
   }

   /** The space kept free left and right of the panel when the window is narrow. */
   protected int panelMargin() {
      return MARGIN;
   }

   protected static int scrollWidth(int width) {
      return width + 14;
   }

   protected static int scrollContentWidth(int width) {
      return scrollWidth(width) - 19;
   }
}
