package org.vexclient.ui;

import java.util.List;

public final class Popup {
   private static final int SCREEN_MARGIN = 8;
   private static final int OWNER_GAP = 4;
   private static Element popup;
   private static Element owner;
   private static int screenWidth;
   private static int screenHeight;

   private Popup() {
   }

   public static void open(Element owner, Element popup, int x, int y) {
      Popup.owner = owner;
      Popup.popup = popup;
      popup.x = clamp(x, popup.width, screenWidth);
      popup.y = clamp(y, popup.height, screenHeight);
   }

   public static void openBelow(Element owner, Element popup, ElementContext ownerContext) {
      openBelow(owner, popup, ownerContext, 0);
   }

   public static void openBelow(Element owner, Element popup, ElementContext ownerContext, int offsetX) {
      int top = Math.max(ownerContext.visibleTop, 8);
      int bottom = Math.min(ownerContext.visibleBottom, screenHeight - 8);
      int below = ownerContext.originY + owner.height + 4;
      int above = ownerContext.originY - 4 - popup.height;
      boolean fitsBelow = below + popup.height <= bottom;
      boolean fitsAbove = above >= top;
      boolean moreRoomBelow = bottom - below >= ownerContext.originY - 4 - top;
      int y = !fitsBelow && (fitsAbove || !moreRoomBelow) ? above : below;
      open(owner, popup, ownerContext.originX + offsetX, y);
   }

   public static void close() {
      popup = null;
      owner = null;
   }

   public static boolean isOpenFor(Element element) {
      return popup != null && owner == element;
   }

   static void reset(int width, int height) {
      close();
      screenWidth = width;
      screenHeight = height;
   }

   static void render(RenderScope renderScope, long elapsed, int mouseX, int mouseY) {
      if (popup != null) {
         ElementRenderer.render(List.of(popup), elapsed, renderScope, mouseX, mouseY);
      }

   }

   static boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (popup == null) {
         return false;
      } else {
         if (isInside(mouseX, mouseY)) {
            ElementRenderer.mouseClicked(List.of(popup), mouseX, mouseY, button);
         } else {
            close();
         }

         return true;
      }
   }

   static boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (popup == null) {
         return false;
      } else {
         ElementRenderer.mouseDragged(List.of(popup), mouseX, mouseY, button, deltaX, deltaY);
         return true;
      }
   }

   static void mouseReleased(double mouseX, double mouseY, int button) {
      if (popup != null) {
         ElementRenderer.mouseReleased(List.of(popup), mouseX, mouseY, button);
      }

   }

   static boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (popup == null) {
         return false;
      } else {
         if (isInside(mouseX, mouseY)) {
            ElementRenderer.mouseScrolled(List.of(popup), mouseX, mouseY, horizontalAmount, verticalAmount);
         } else {
            close();
         }

         return true;
      }
   }

   /** Sends a key press to the open popup if it has focus (like a color picker's hex box); returns whether it took it. */
   static boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (popup == null || !popup.focused) {
         return false;
      }
      ElementRenderer.keyPressed(List.of(popup), keyCode, scanCode, modifiers);
      return true;
   }

   private static boolean isInside(double mouseX, double mouseY) {
      return mouseX >= (double)popup.x && mouseX <= (double)(popup.x + popup.width) && mouseY >= (double)popup.y && mouseY <= (double)(popup.y + popup.height);
   }

   private static int clamp(int position, int size, int screenSize) {
      return Math.max(8, Math.min(position, screenSize - 8 - size));
   }
}
