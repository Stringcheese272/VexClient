package org.vexclient.ui;

import java.util.ArrayList;
import java.util.List;

public class ElementRenderer {
   public static void draw(List<Element> elements, Element element) {
      synchronized(elements) {
         elements.add(element);
      }

      if (element.animation != null) {
         element.animation.init(element);
      }

   }

   public static void render(List<Element> elements, long elapsed, RenderScope renderScope, int mouseX, int mouseY) {
      render(elements, elapsed, renderScope, mouseX, mouseY, ElementContext.Frame.SCREEN);
   }

   public static void render(List<Element> elements, long elapsed, RenderScope renderScope, int mouseX, int mouseY, ElementContext.Frame frame) {
      for(Element element : elements) {
         element.playAnimationFrame(elapsed);
         if (!(element.opacity <= 0.0F)) {
            renderScope.getMatrixStack().push();
            renderScope.setOpacity(element.opacity);
            renderScope.getMatrixStack().translate((float)element.x, (float)element.y);
            renderScope.getMatrixStack().scale(element.scale, element.scale);
            element.render(renderScope, new ElementContext(elapsed, mouseX, mouseY, frame, element));
            renderScope.getMatrixStack().pop();
         }
      }

   }

   public static void mouseClicked(List<Element> elements, double mouseX, double mouseY, int button) {
      if (button == 0) {
         for(Element element : new ArrayList<>(elements)) {
            element.focused = false;
            int adjustedMouseX = (int)mouseX - element.x;
            int adjustedMouseY = (int)mouseY - element.y;
            element.mouseClicked((double)((float)adjustedMouseX * element.scale), (double)((float)adjustedMouseY * element.scale), button);
            if (element.opacity > 0.0F && Utils.isHovering(adjustedMouseX, adjustedMouseY, element.width, element.height, element.scale)) {
               element.focused = true;
               element.click((int)((float)adjustedMouseX * element.scale), (int)((float)adjustedMouseY * element.scale));
            }
         }
      }

   }

   public static void mouseScrolled(List<Element> elements, double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      for(Element element : new ArrayList<>(elements)) {
         if (Utils.isHovering((int)mouseX - element.x, (int)mouseY - element.y, element.width, element.height, element.scale)) {
            element.scroll((int)mouseX - element.x, (int)mouseY - element.y, horizontalAmount, verticalAmount);
         }
      }

   }

   public static void keyPressed(List<Element> elements, int keyCode, int scanCode, int modifiers) {
      for(Element element : new ArrayList<>(elements)) {
         if (element.focused && element.opacity > 0.0F) {
            element.keyPressed(keyCode, scanCode, modifiers);
            char typedChar = Utils.getCharFromKey(keyCode, modifiers);
            if (typedChar != 0) {
               element.charTyped(typedChar);
            }
         }
      }

   }

   public static void mouseDragged(List<Element> elements, double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      for(Element element : new ArrayList<>(elements)) {
         element.mouseDragged(mouseX - (double)element.x, mouseY - (double)element.y, button, deltaX, deltaY);
      }

   }

   public static void mouseReleased(List<Element> elements, double mouseX, double mouseY, int button) {
      for(Element element : new ArrayList<>(elements)) {
         element.mouseReleased(mouseX - (double)element.x, mouseY - (double)element.y, button);
      }

   }
}
