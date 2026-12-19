package org.vexclient.ui.anim;

import org.vexclient.config.AnimationConfig;
import org.vexclient.ui.Element;

public class SlideFade extends Animation {
   public Fade fade;
   public SlideY slideY;

   public SlideFade(int duration, int offset) {
      super(duration);
      this.fade = new Fade(duration);
      this.slideY = new SlideY(duration, offset);
   }

   public SlideFade(AnimationConfig config, int offset) {
      super(config);
      this.fade = new Fade(this.duration);
      this.slideY = new SlideY(this.duration, offset);
   }

   public void tick(double progress, Element element) {
      this.fade.delay = this.delay;
      this.fade.duration = this.duration;
      this.slideY.delay = this.delay;
      this.slideY.duration = this.duration;
      this.fade.tick(progress, element);
      this.slideY.tick(progress, element);
   }

   public void init(Element element) {
      this.fade.init(element);
      this.slideY.init(element);
   }
}
