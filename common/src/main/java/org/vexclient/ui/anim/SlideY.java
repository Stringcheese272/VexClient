package org.vexclient.ui.anim;

import org.vexclient.config.AnimationConfig;
import org.vexclient.ui.Element;

public class SlideY extends Animation {
   int offset = 20;
   double startY;

   public SlideY(AnimationConfig config) {
      super(config);
   }

   public SlideY(AnimationConfig config, int offset) {
      super(config);
      this.offset = offset;
   }

   public SlideY(int duration) {
      super(duration);
   }

   public SlideY(int duration, int offset) {
      super(duration);
      this.offset = offset;
   }

   public void init(Element element) {
      this.startY = (double)(element.y - this.offset);
      element.y = (int)this.startY;
   }

   public void tick(double progress, Element element) {
      double currentY = this.startY + (double)this.offset * progress;
      element.y = (int)currentY;
   }
}
