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
}
