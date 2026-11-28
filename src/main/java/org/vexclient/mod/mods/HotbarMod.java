package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.mod.VanillaHudMod;

/** Move and resize the hotbar. */
public class HotbarMod extends VanillaHudMod {
   public static HotbarMod INSTANCE;
   private static final BoolProperty enabled = Property.bool(false);
   private static final int WIDTH = 182;
   private static final int HEIGHT = 22;

   public HotbarMod() {
      super((new ModSpec("Hotbar", "hotbar")).description("Move and resize your hotbar").version("v0.1.0").tags("HUD"), enabled, new ModLayout(WIDTH, HEIGHT));
      INSTANCE = this;
   }

   protected float vanillaX(int screenWidth) {
      return screenWidth / 2.0F - 91.0F;
   }

   protected float vanillaY(int screenHeight) {
      return screenHeight - 22.0F;
   }

   protected int boxWidth() {
      return WIDTH;
   }

   protected int boxHeight() {
      return HEIGHT;
   }

   public void renderPreview(org.vexclient.ui.RenderScope scope) {
      scope.drawRectangle(0, 0, 182, 22, 0xA0000000);
      for (int i = 0; i < 9; ++i) {
         scope.drawBorder(1 + i * 20, 1, 20, 20, 0x50FFFFFF);
      }
      scope.drawBorder(-1, -1, 24, 24, 0xFFFFFFFF);
      scope.drawBorder(0, 0, 22, 22, 0xFFFFFFFF);
   }
}
