package org.vexclient.mod;

import org.vexclient.ui.RenderScope;

public interface HudMod {
   ModLayout getDimensions();

   void renderDummy(RenderScope var1);

   void renderHud(RenderScope var1);

   /** Called the first time this HUD is turned on, to put it somewhere sensible (screen size in GUI pixels). */
   /** Whether to draw the background box this frame (e.g. not when there is nothing to show). */
   default boolean showBackground() {
      return true;
   }

   default void placeDefault(int screenWidth, int screenHeight) {
   }

   /**
    * In the HUD mover, the mouse was pressed on this HUD at (x, y) in its own unscaled coordinates.
    * Return true to handle it here (a button, a bar) instead of starting to move the HUD.
    */
   default boolean hudClicked(int x, int y) {
      return false;
   }

   /** The mouse moved with the button held, after {@link #hudClicked} returned true. */
   default void hudDragged(int x, int y) {
   }

   /** The mouse button was let go, after {@link #hudClicked} returned true. */
   default void hudReleased(int x, int y) {
   }

   /** Where the mouse is over this HUD in the HUD mover (its own coordinates), or (-1, -1) when it isn't. */
   default void hudHover(int x, int y) {
   }
}
