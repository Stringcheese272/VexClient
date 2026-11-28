package org.vexclient.ui.components.inputs;

import java.util.List;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.ElementRenderer;
import org.vexclient.ui.RenderScope;

public class CurveOptions extends Element {
   public static final int GAP = 8;
   private final List<Element> children;

   public CurveOptions(OptionList list, int current) {
      CurvePreview preview = new CurvePreview(() -> list.getHovered() >= 0 ? list.getHovered() : current);
      preview.position(0, 0);
      list.position(preview.width + 8, 0);
      this.children = List.of(preview, list);
      this.width = list.x + list.width;
      this.height = Math.max(preview.height, list.height);
   }

   public int getListX() {
      return ((Element)this.children.get(1)).x;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      ElementRenderer.render(this.children, ctx.elapsed, renderScope, ctx.mouseX, ctx.mouseY, ctx.childFrame());
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      ElementRenderer.mouseClicked(this.children, mouseX, mouseY, button);
   }

   public void scroll(int mouseX, int mouseY, double horizontalAmount, double verticalAmount) {
      ElementRenderer.mouseScrolled(this.children, (double)mouseX, (double)mouseY, horizontalAmount, verticalAmount);
   }
}
