package org.vexclient.ui.screens;

import org.vexclient.common.provider.Providers;
import org.vexclient.config.AnimationConfig;
import org.vexclient.config.Config;
import org.vexclient.config.ConfigManager;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.anim.Fade;
import org.vexclient.ui.anim.SlideY;
import org.vexclient.ui.components.HudLayoutEditor;
import org.vexclient.ui.elements.AnimationStagger;
import org.vexclient.ui.elements.Button;
import org.vexclient.ui.elements.ImageTexture;
import org.vexclient.ui.resources.Textures;

/** In-game menu. HUD elements can be dragged and resized directly on this screen. */
public class ShiftMenu extends VexScreen {
   private static final int MODS_WIDTH = 120;
   private static final int ROW_HEIGHT = 40;
   private final HudLayoutEditor hudEditor = new HudLayoutEditor();
   private int rowX;
   private int rowY;
   private int rowWidth;

   public ShiftMenu() {
      super("Shift Menu");
   }

   protected FloatProperty getScaleSetting() {
      return Config.hudMenuScale;
   }

   public void ui() {
      this.draw((new ImageTexture(Textures.LOGO_TEXT)).dimensions(98, 10).center(this.width, this.height, 0, -36).animation(new Fade(AnimationConfig.logo.duration.value)));
      this.draw((new ImageTexture(Config.getLogo())).dimensions(98, 98).center(this.width, this.height, 0, -80).animation(new SlideY(AnimationConfig.logo, -20)));
      AnimationStagger stagger = new AnimationStagger(AnimationConfig.shiftMenu.stagger.value);
      int x = 0;
      stagger.draw((new Button("Mods", () -> Providers.vex.getClient().setScreen((VexScreen)(new ModMenu())))).dimensions(MODS_WIDTH, ROW_HEIGHT).position(x, 0).animation(new Fade(AnimationConfig.shiftMenu)));
      x += MODS_WIDTH;
      this.rowWidth = x;
      this.rowX = (this.width - x) / 2;
      this.rowY = (this.height - ROW_HEIGHT) / 2;
      this.draw(stagger.position(this.rowX, this.rowY));
   }

   /** Whether a point in this screen's (scaled) coordinates is over the menu buttons. */
   private boolean isOverMenu(double x, double y) {
      return x >= (double)this.rowX && x <= (double)(this.rowX + this.rowWidth) && y >= (double)this.rowY && y <= (double)(this.rowY + ROW_HEIGHT);
   }

   public void render(RenderScope renderScope, int mouseX, int mouseY, float delta, long elapsed) {
      // HUDs live in unscaled GUI space; mouseX/mouseY arrive divided by this screen's scale.
      double guiX = (double)((float)mouseX * this.scale);
      double guiY = (double)((float)mouseY * this.scale);
      this.hudEditor.render(renderScope, guiX, guiY, !this.isOverMenu((double)mouseX, (double)mouseY));
      super.render(renderScope, mouseX, mouseY, delta, elapsed);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (!this.isOverMenu(mouseX / (double)this.scale, mouseY / (double)this.scale) && this.hudEditor.mouseClicked(mouseX, mouseY, button)) {
         return true;
      }
      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (this.hudEditor.mouseDragged(mouseX, mouseY, this.provider.getWidth(), this.provider.getHeight())) {
         return true;
      }
      return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      this.hudEditor.mouseReleased(button, mouseX, mouseY);
      return super.mouseReleased(mouseX, mouseY, button);
   }

   public void onClose() {
      ConfigManager.save();
   }
}
