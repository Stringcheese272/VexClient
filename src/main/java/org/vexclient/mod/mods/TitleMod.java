package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.mod.VanillaHudMod;

/** Move and resize titles and subtitles (the big text servers show in the middle of the screen). */
public class TitleMod extends VanillaHudMod {
   public static TitleMod INSTANCE;
   private static final BoolProperty enabled = Property.bool(false);
   private static final int WIDTH = 320;
   private static final int HEIGHT = 70;

   public TitleMod() {
      super((new ModSpec("Titles", "titles")).description("Move and resize titles and subtitles").version("v0.1.0").tags("HUD"), enabled, new ModLayout(WIDTH, HEIGHT));
      INSTANCE = this;
   }

   // Vanilla centres titles on the middle of the screen: the title (4x size) starts 40 pixels above it
   // and the subtitle (2x size) ends about 28 pixels below it.
   protected float vanillaX(int screenWidth) {
      return screenWidth / 2.0F - WIDTH / 2.0F;
   }

   protected float vanillaY(int screenHeight) {
      return screenHeight / 2.0F - 41.0F;
   }

   protected int boxWidth() {
      return WIDTH;
   }

   protected int boxHeight() {
      return HEIGHT;
   }

   public void renderPreview(org.vexclient.ui.RenderScope scope) {
      this.centeredText(scope, "Title", 2.0F, 1, -1);
      this.centeredText(scope, "Subtitle", 1.0F, 51, -1);
   }
}
