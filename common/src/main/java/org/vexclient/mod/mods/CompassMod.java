package org.vexclient.mod.mods;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** A compass strip across the top of the screen, centred on the way you're facing. */
public class CompassMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showDegrees = Property.bool(true);
   private static final int WIDTH = 300;
   private static final int VISIBLE_DEGREES = 120;
   private static final int TICK_EVERY = 15;
   private static final ModLayout layout = new ModLayout(WIDTH, 40);
   // Minecraft yaw: 0 = south, 90 = west, 180 = north, 270 = east.
   private static final String[] LABELS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

   public CompassMod() {
      super((new ModSpec("Compass", "compass")).description("Shows which way you're facing").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showDegrees.named("Show degrees").description("Show your exact heading under the compass"),
         layout.prop());
   }

   public void placeDefault(int screenWidth, int screenHeight) {
      layout.x.value = (int)((screenWidth - WIDTH * layout.scale.value) / 2);
      layout.y.value = 4;
   }

   public void renderHud(RenderScope scope) {
      LocalPlayer player = VexClient.client.player;
      this.draw(scope, player == null ? 180.0F : player.getYRot());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 200.0F);
   }

   private void draw(RenderScope scope, float yaw) {
      int color = layout.fgColor.value;
      int font = layout.font.value;
      float pxPerDegree = (float)WIDTH / VISIBLE_DEGREES;
      float heading = Mth.positiveModulo(yaw, 360.0F);
      int labelY = 8;

      for (int deg = 0; deg < 360; deg += TICK_EVERY) {
         float delta = Mth.wrapDegrees(deg - heading);
         if (Math.abs(delta) > VISIBLE_DEGREES / 2.0F) {
            continue;
         }
         int x = Math.round(WIDTH / 2.0F + delta * pxPerDegree);
         if (deg % 45 == 0) {
            String label = LABELS[deg / 45];
            int w = Fonts.getWidth(label, font);
            scope.drawText(label, x - w / 2, labelY, font, color);
         } else {
            scope.drawRectangle(x, labelY + 6, 2, 8, color);
         }
      }

      // Centre marker
      scope.drawRectangle(WIDTH / 2 - 1, 0, 2, 6, color);
      int height = labelY + Fonts.getHeight();
      if (showDegrees.value) {
         String degrees = Math.round(Mth.positiveModulo(heading + 180.0F, 360.0F)) + "°";
         int w = Fonts.getWidth(degrees, font);
         scope.drawText(degrees, (WIDTH - w) / 2, height + 2, font, color);
         height += 2 + Fonts.getHeight();
      }

      layout.width = WIDTH;
      layout.height = height;
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
