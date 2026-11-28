package org.vexclient.impl.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class Screens {
   private Screens() {
   }

   public static @Nullable Screen current() {
      return org.vexclient.impl.compat.McCompat.screen();
   }

   public static void set(@Nullable Screen screen) {
      org.vexclient.impl.compat.McCompat.setScreen(screen);
   }

   public static void clearOverlay() {
      org.vexclient.impl.compat.McCompat.setOverlay((Overlay)null);
   }
}
