package org.vexclient.impl.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class Screens {
   private Screens() {
   }

   public static @Nullable Screen current() {
      return Minecraft.getInstance().screen;
   }

   public static void set(@Nullable Screen screen) {
      Minecraft.getInstance().setScreen(screen);
   }

   public static void clearOverlay() {
      Minecraft.getInstance().setOverlay((Overlay)null);
   }
}
