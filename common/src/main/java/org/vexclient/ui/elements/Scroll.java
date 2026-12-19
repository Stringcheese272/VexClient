package org.vexclient.ui.elements;

import java.util.ArrayList;
import java.util.List;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.ElementRenderer;
import org.vexclient.ui.RenderScope;

public class Scroll extends Element {
   private static final double SCROLL_SPEED = (double)24.0F;
   private static final int END_SPACE = 10;
   private static final int BAR_WIDTH = 5;
   private static final int BAR_INSET = 5;
   private static final int MIN_THUMB = 20;
   public static final int SCROLLBAR_SPACE = 19;
   int padding = 0;
   boolean background = true;
   protected List<Element> children = new ArrayList();
   /** How quickly the list glides to where the wheel sent it: higher is snappier. */
   private static final double SMOOTHING = 18.0;
   private double scroll = (double)0.0F;
   private double target = (double)0.0F;
   private long lastFrame = 0L;
   private int maxScroll = 0;
   private Integer thumbGrab = null;

   public Scroll(int padding) {
      this.padding = padding;
   }

   public void draw(Element element) {
      ElementRenderer.draw(this.children, element);
   }

   public Scroll noBackground() {
      this.background = false;
      return this;
   }

   public void clear() {
      this.children.clear();
      this.scroll = (double)0.0F;
      this.target = (double)0.0F;
      this.maxScroll = 0;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      this.updateMaxScroll();
      this.animate();
      int offset = this.getOffset();
      if (this.background) {
         renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.BG_RADIUS.value, Theme.BACKGROUND.value);
      }

      renderScope.enableScissor(this.padding, this.padding, this.width - this.padding, this.height - this.padding);
      renderScope.getMatrixStack().push();
      renderScope.getMatrixStack().translate((float)this.padding, (float)(-offset + this.padding));
      ElementRenderer.render(this.children, ctx.elapsed, renderScope, ctx.mouseX - this.padding, ctx.mouseY - this.padding + offset, ctx.childFrame(this.padding, this.padding - offset, this.padding, this.height - this.padding));
      renderScope.getMatrixStack().pop();
      renderScope.disableScissor();
      if (this.maxScroll > 0) {
         boolean active = this.thumbGrab != null || ctx.isHovering(this.getBarX() - 5, 0, 15, this.height);
         renderScope.drawRoundedRectangle(this.getBarX(), this.getThumbY(), 5, this.getThumbHeight(), 2, active ? Theme.SCROLL.value : Theme.withAlpha(0.7F, Theme.SCROLL.value));
      }

   }

   public void scroll(int mouseX, int mouseY, double horizontalAmount, double verticalAmount) {
      this.target = this.clamp(this.target - verticalAmount * SCROLL_SPEED * 1.5);
   }

   public void keyPressed(int keyCode, int scanCode, int modifiers) {
      ElementRenderer.keyPressed(this.children, keyCode, scanCode, modifiers);
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      if (!(mouseX < (double)0.0F) && !(mouseY < (double)0.0F) && !(mouseX > (double)this.width) && !(mouseY > (double)this.height)) {
         if (this.maxScroll > 0 && mouseX >= (double)(this.getBarX() - 5)) {
            int thumbY = this.getThumbY();
            int thumbHeight = this.getThumbHeight();
            boolean onThumb = mouseY >= (double)thumbY && mouseY <= (double)(thumbY + thumbHeight);
            this.thumbGrab = onThumb ? (int)mouseY - thumbY : thumbHeight / 2;
            this.dragThumb(mouseY);
         } else {
            ElementRenderer.mouseClicked(this.children, mouseX - (double)this.padding, mouseY - (double)this.padding + (double)this.getOffset(), button);
         }
      } else {
         for(Element child : this.children) {
            child.focused = false;
         }

      }
   }

   public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (this.thumbGrab != null) {
         this.dragThumb(mouseY);
      } else {
         ElementRenderer.mouseDragged(this.children, mouseX - (double)this.padding, mouseY - (double)this.padding + (double)this.getOffset(), button, deltaX, deltaY);
      }
   }

   public void mouseReleased(double mouseX, double mouseY, int button) {
      this.thumbGrab = null;
      ElementRenderer.mouseReleased(this.children, mouseX - (double)this.padding, mouseY - (double)this.padding + (double)this.getOffset(), button);
   }

   private void dragThumb(double mouseY) {
      int travel = this.getTrackHeight() - this.getThumbHeight();
      if (travel > 0) {
         this.setScroll((mouseY - (double)this.thumbGrab - (double)5.0F) / (double)travel * (double)this.maxScroll);
      }

   }

   /** How far down the list is scrolled (where it is heading, if it is still gliding). */
   public double position() {
      return this.target;
   }

   /** Puts the list back at a position, e.g. after it was rebuilt. Held within range when it is next drawn. */
   public void jumpTo(double value) {
      this.scroll = Math.max(0.0, value);
      this.target = this.scroll;
   }

   /** Jumps straight to a position, as when dragging the scrollbar. */
   private void setScroll(double value) {
      this.scroll = this.clamp(value);
      this.target = this.scroll;
   }

   private double clamp(double value) {
      return Math.max((double)0.0F, Math.min((double)this.maxScroll, value));
   }

   /** Eases the shown position toward the wheel's target, at the same speed at any frame rate. */
   private void animate() {
      long now = System.nanoTime();
      double dt = this.lastFrame == 0L ? 0.0 : Math.min(0.1, (double)(now - this.lastFrame) / 1.0E9);
      this.lastFrame = now;
      this.target = this.clamp(this.target);
      this.scroll = this.clamp(this.scroll);
      double diff = this.target - this.scroll;
      if (Math.abs(diff) < 0.3) {
         this.scroll = this.target;
      } else {
         this.scroll += diff * (1.0 - Math.exp(-SMOOTHING * dt));
      }
   }

   private int getOffset() {
      return (int)Math.round(this.scroll);
   }

   private void updateMaxScroll() {
      int bottom = 0;

      for(Element element : this.children) {
         bottom = Math.max(bottom, element.y + element.height);
      }

      int overflow = bottom + this.padding * 2 - this.height;
      this.maxScroll = overflow > 0 ? overflow + 10 : 0;
   }

   private int getBarX() {
      return this.width - 5 - 5;
   }

   private int getTrackHeight() {
      return this.height - 10;
   }

   private int getThumbHeight() {
      int track = this.getTrackHeight();
      return Math.max(20, (int)((long)track * (long)this.height / (long)(this.height + this.maxScroll)));
   }

   private int getThumbY() {
      int travel = this.getTrackHeight() - this.getThumbHeight();
      return 5 + (int)((double)travel * (this.scroll / (double)this.maxScroll));
   }
}
