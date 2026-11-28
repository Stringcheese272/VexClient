package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.mod.VanillaHudMod;

/** Move and resize the action bar (the text above the hotbar). */
public class ActionBarMod extends VanillaHudMod {
   public static ActionBarMod INSTANCE;
   private static final BoolProperty enabled = Property.bool(false);
   private static final int WIDTH = 200;
   private static final int HEIGHT = 14;

   public ActionBarMod() {
      super((new ModSpec("Action Bar", "actionbar")).description("Move and resize the text above your hotbar").version("v0.1.0").tags("HUD"), enabled, new ModLayout(WIDTH, HEIGHT));
      INSTANCE = this;
   }

   // Vanilla centres the text on (width / 2, height - 68).
   protected float vanillaX(int screenWidth) {
      return screenWidth / 2.0F - WIDTH / 2.0F;
   }

   protected float vanillaY(int screenHeight) {
      return screenHeight - 68.0F - HEIGHT / 2.0F;
   }

   protected int boxWidth() {
      return WIDTH;
   }

   protected int boxHeight() {
      return HEIGHT;
   }

   public void renderPreview(org.vexclient.ui.RenderScope scope) {
      this.centeredText(scope, "Action bar message", 0.5F, 3, -1);
   }
}
