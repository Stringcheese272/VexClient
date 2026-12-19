package org.vexclient.ui.elements;

import java.util.ArrayList;
import java.util.List;
import org.vexclient.config.AnimationConfig;
import org.vexclient.config.Config;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.ElementRenderer;
import org.vexclient.ui.RenderScope;

public class AnimationStagger extends Element {
   protected List<Element> children = new ArrayList();
   public int delay;
   public int start = 0;

   public AnimationStagger(int delay) {
      this.delay = delay;
   }

   public AnimationStagger(AnimationConfig config) {
      this.delay = config.stagger.value;
   }

   public AnimationStagger after(int start) {
      this.start = start;
      return this;
   }

   public void draw(Element element) {
      if (!Config.stagger.value) {
         element.animation = null;
      }

      if (element.animation != null) {
         element.animation.delay = this.start + this.delay * this.children.size();
      }

      ElementRenderer.draw(this.children, element);
      this.height = Math.max(this.height, element.y + element.height);
      this.width = Math.max(this.width, element.x + element.width);
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      ElementRenderer.render(this.children, ctx.elapsed, renderScope, ctx.mouseX, ctx.mouseY, ctx.childFrame());
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      ElementRenderer.mouseClicked(this.children, mouseX, mouseY, button);
   }

   public void keyPressed(int keyCode, int scanCode, int modifiers) {
      ElementRenderer.keyPressed(this.children, keyCode, scanCode, modifiers);
   }

   public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      ElementRenderer.mouseDragged(this.children, mouseX, mouseY, button, deltaX, deltaY);
   }

   public void mouseReleased(double mouseX, double mouseY, int button) {
      ElementRenderer.mouseReleased(this.children, mouseX, mouseY, button);
   }
}
