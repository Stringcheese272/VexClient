package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.mixins.BossHealthOverlayAccessor;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.mod.VanillaHudMod;

/** Move and resize boss bars. */
public class BossBarMod extends VanillaHudMod {
   public static BossBarMod INSTANCE;
   private static final BoolProperty enabled = Property.bool(false);
   private static final int WIDTH = 182;
   private static final int BAR_HEIGHT = 19;

   public BossBarMod() {
      super((new ModSpec("Boss Bar", "bossbar")).description("Move and resize boss health bars").version("v0.1.0").tags("HUD"), enabled, new ModLayout(WIDTH, BAR_HEIGHT));
      INSTANCE = this;
   }

   // Vanilla draws the first bar's name at y = 3 and each bar 19 pixels below the last.
   protected float vanillaX(int screenWidth) {
      return screenWidth / 2.0F - 91.0F;
   }

   protected float vanillaY(int screenHeight) {
      return 2.0F;
   }

   protected int boxWidth() {
      return WIDTH;
   }

   protected int boxHeight() {
      var overlay = org.vexclient.impl.compat.McCompat.bossOverlay();
      int bars = overlay == null ? 0 : ((BossHealthOverlayAccessor)overlay).vex$getEvents().size();
      return BAR_HEIGHT * Math.max(1, bars);
   }

   public void placeDefault(int screenWidth, int screenHeight) {
      super.placeDefault(screenWidth, screenHeight);
      this.layout.y.value = 2;
   }

   public void renderPreview(org.vexclient.ui.RenderScope scope) {
      this.centeredText(scope, "Boss Name", 0.5F, 0, -1);
      scope.drawRectangle(0, 10, 182, 5, 0xFF3A1E3A);
      scope.drawRectangle(0, 10, 120, 5, 0xFFE33ED1);
   }
}
