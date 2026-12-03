package org.vexclient.ui;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.vexclient.config.Config;
import org.vexclient.config.property.FloatProperty;

public abstract class VexScreen {
   private static final int BLUR_FADE_IN = 700;
   public int width;
   public int height;
   public String title;
   public float scale = 0.5F;
   private boolean mouseDown = false;
   public List<Element> elements = new ArrayList();
   public float backgroundOpacity = 1.0F;
   public Instant start = null;
   public boolean blurBackground = true;
   public ScreenProvider provider;

   public VexScreen(String title) {
      this.title = title;
   }

   public int getBackgroundBlur() {
      if (this.blurBackground && this.start != null) {
         long elapsed = Duration.between(this.start, Instant.now()).toMillis();
         return Math.round((float)Config.backgroundBlur.value * Math.min((float)elapsed / 700.0F, 1.0F));
      } else {
         return 0;
      }
   }

   protected FloatProperty getScaleSetting() {
      return Config.menuScale;
   }

   public float getScale() {
      float fit = Math.min((float)this.provider.getWidth() / 320.0F, (float)this.provider.getHeight() / 240.0F);
      return 0.5F * Math.min(this.getScaleSetting().value, Math.max(1.0F, fit));
   }

   public void updateScale() {
      if (!this.mouseDown && this.getScale() != this.scale) {
         this.init();
      }

   }

   public void init() {
      this.elements.clear();
      this.scale = this.getScale();
      this.width = (int)((float)this.provider.getWidth() / this.scale);
      this.height = (int)((float)this.provider.getHeight() / this.scale);
      Popup.reset(this.width, this.height);
      this.ui();
   }

   public abstract void ui();

   public void draw(Element element) {
      ElementRenderer.draw(this.elements, element);
   }

   public void render(RenderScope renderScope, int mouseX, int mouseY, float delta, long elapsed) {
      renderScope.getMatrixStack().push();
      renderScope.getMatrixStack().scale(this.scale, this.scale);
      ElementRenderer.render(new ArrayList(this.elements), elapsed, renderScope, mouseX, mouseY);
      Popup.render(renderScope, elapsed, mouseX, mouseY);
      renderScope.getMatrixStack().pop();
      Toasts.render(renderScope, this.provider.getWidth(), 6);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (org.vexclient.ui.components.inputs.KeybindingSelector.captureMouseButton(button)) {
         return true;
      }

      this.mouseDown = true;
      mouseX /= (double)this.scale;
      mouseY /= (double)this.scale;
      if (!Popup.mouseClicked(mouseX, mouseY, button)) {
         ElementRenderer.mouseClicked(this.elements, mouseX, mouseY, button);
      }

      return false;
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      mouseX /= (double)this.scale;
      mouseY /= (double)this.scale;
      if (!Popup.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
         ElementRenderer.mouseDragged(this.elements, mouseX, mouseY, button, deltaX, deltaY);
      }

      return false;
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      this.mouseDown = false;
      mouseX /= (double)this.scale;
      mouseY /= (double)this.scale;
      Popup.mouseReleased(mouseX, mouseY, button);
      ElementRenderer.mouseReleased(this.elements, mouseX, mouseY, button);
      return false;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      mouseX /= (double)this.scale;
      mouseY /= (double)this.scale;
      if (!Popup.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
         ElementRenderer.mouseScrolled(this.elements, mouseX, mouseY, horizontalAmount, verticalAmount);
      }

      return false;
   }

   public void resize(int width, int height) {
      this.init();
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (Popup.keyPressed(keyCode, scanCode, modifiers)) {
         return false;
      }
      ElementRenderer.keyPressed(this.elements, keyCode, scanCode, modifiers);
      return false;
   }

   /** Whether Esc closes this screen. */
   public boolean shouldCloseOnEsc() {
      return true;
   }

   public boolean shouldPause() {
      return true;
   }

   public void onClose() {
   }

   public interface ScreenProvider {
      void close();

      int getWidth();

      int getHeight();
   }
}
