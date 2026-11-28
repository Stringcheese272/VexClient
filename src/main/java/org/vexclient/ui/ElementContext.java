package org.vexclient.ui;

public class ElementContext {
   public int mouseX;
   public int mouseY;
   public int originX;
   public int originY;
   public int visibleTop;
   public int visibleBottom;
   public int elementWidth;
   public int elementHeight;
   public float elementScale;
   public long elapsed;

   public ElementContext(long elapsed, int mouseX, int mouseY, Frame frame, Element e) {
      this.mouseX = mouseX - e.x;
      this.mouseY = mouseY - e.y;
      this.originX = frame.x() + e.x;
      this.originY = frame.y() + e.y;
      this.visibleTop = frame.visibleTop();
      this.visibleBottom = frame.visibleBottom();
      this.elementWidth = e.width;
      this.elementHeight = e.height;
      this.elementScale = e.scale;
      this.elapsed = elapsed;
   }

   public Frame childFrame(int dx, int dy, int clipTop, int clipBottom) {
      return new Frame(this.originX + dx, this.originY + dy, Math.max(this.visibleTop, this.originY + clipTop), Math.min(this.visibleBottom, this.originY + clipBottom));
   }

   public Frame childFrame() {
      return new Frame(this.originX, this.originY, this.visibleTop, this.visibleBottom);
   }

   public boolean isHovering() {
      return Utils.isHovering(this.mouseX, this.mouseY, this.elementWidth, this.elementHeight, this.elementScale);
   }

   public boolean isHovering(int x, int y, int width, int height) {
      return Utils.isHovering(this.mouseX - x, this.mouseY - y, width, height, this.elementScale);
   }

   public static record Frame(int x, int y, int visibleTop, int visibleBottom) {
      public static final Frame SCREEN = new Frame(0, 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
   }
}
