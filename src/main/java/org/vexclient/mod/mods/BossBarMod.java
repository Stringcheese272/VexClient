package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.mixins.BossHealthOverlayAccessor;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.mod.VanillaHudMod;

/** Move and resize boss bars, and optionally redraw them in custom colors. */
public class BossBarMod extends VanillaHudMod {
   public static BossBarMod INSTANCE;
   private static final BoolProperty enabled = Property.bool(false);
   private static final int WIDTH = 182;
   private static final int BAR_HEIGHT = 19;
   private static final SelectProperty style = Property.select(1, "Vanilla", "Custom");
   private static final ColorProperty barColor = Property.color(0xFFE33ED1);
   private static final ColorProperty backgroundColor = Property.color(0xFF3A1E3A);

   /** Draws a filled rectangle from (x1, y1) to (x2, y2) on whatever GUI target the game version uses. */
   public interface Fill {
      void fill(int x1, int y1, int x2, int y2, int color);
   }

   public BossBarMod() {
      super((new ModSpec("Boss Bar", "bossbar")).description("Move, resize and recolor boss health bars").version("v0.2.0").tags("HUD"), enabled, new ModLayout(WIDTH, BAR_HEIGHT),
         style.named("Style").description("Custom redraws the bar in your own colors"),
         barColor.named("Bar color").description("Color of the filled part of the bar"),
         backgroundColor.named("Background color").description("Color of the empty part of the bar"));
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

   /**
    * Draws one layer of a boss bar in the custom colors instead of the vanilla sprite. Called with
    * the bar's full width for the background and with the filled width for the progress part.
    * Returns false (draw vanilla) when the style is Vanilla.
    */
   public static boolean drawCustom(Fill fill, int x, int y, int width, boolean background) {
      if (!enabled.value || style.value != 1) {
         return false;
      }
      if (width > 0) {
         fill.fill(x, y, x + width, y + 5, background ? backgroundColor.value : barColor.value);
      }
      return true;
   }

   public void renderPreview(org.vexclient.ui.RenderScope scope) {
      this.centeredText(scope, "Boss Name", 0.5F, 0, -1);
      boolean custom = style.value == 1;
      scope.drawRectangle(0, 10, 182, 5, custom ? backgroundColor.value : 0xFF3A1E3A);
      scope.drawRectangle(0, 10, 120, 5, custom ? barColor.value : 0xFFE33ED1);
   }
}
