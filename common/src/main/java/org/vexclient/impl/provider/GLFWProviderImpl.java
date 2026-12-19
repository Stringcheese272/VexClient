package org.vexclient.impl.provider;

import org.lwjgl.glfw.GLFW;
import org.vexclient.common.provider.GLFWProvider;
import org.vexclient.impl.ui.Screens;
import org.vexclient.core.VexClient;

public class GLFWProviderImpl implements GLFWProvider {
   public boolean isKeyPressed(int key) {
      long window = VexClient.client.getWindow().handle();
      return GLFW.glfwGetKey(window, key) == 1 && Screens.current() == null;
   }

   public boolean isMouseButtonPressed(int button) {
      long window = VexClient.client.getWindow().handle();
      return GLFW.glfwGetMouseButton(window, button) == 1 && Screens.current() == null;
   }

   public String getKeyName(int key) {
      return GLFW.glfwGetKeyName(key, GLFW.glfwGetKeyScancode(key));
   }
}
