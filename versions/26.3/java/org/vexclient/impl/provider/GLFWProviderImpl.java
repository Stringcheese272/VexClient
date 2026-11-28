package org.vexclient.impl.provider;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLMouse;
import org.vexclient.common.provider.GLFWProvider;
import org.vexclient.impl.ui.Screens;

/** Key and mouse state on 26.3, which uses SDL. Keys come in as GLFW codes (see {@link Keys}). */
public class GLFWProviderImpl implements GLFWProvider {
   public boolean isKeyPressed(int key) {
      int sdl = Keys.toGame(key);
      return sdl >= 0 && InputConstants.isKeyDown(sdl) && Screens.current() == null;
   }

   public boolean isMouseButtonPressed(int button) {
      int sdl = Keys.mouseButtonToGame(button);
      return sdl > 0 && (SDLMouse.nSDL_GetMouseState(0L, 0L) & 1 << sdl - 1) != 0 && Screens.current() == null;
   }

   public String getKeyName(int key) {
      int sdl = Keys.toGame(key);
      return sdl < 0 ? null : InputConstants.Type.KEYBOARD.getOrCreate(sdl).getDisplayName().getString();
   }
}
