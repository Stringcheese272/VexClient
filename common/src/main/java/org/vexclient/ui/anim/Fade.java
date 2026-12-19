package org.vexclient.ui.anim;

import org.vexclient.config.AnimationConfig;
import org.vexclient.ui.Element;

public class Fade extends Animation {
   float targetOpacity;

   public Fade(int duration) {
      super(duration);
   }

   public Fade(AnimationConfig config) {
      super(config);
   }

   public void tick(double progress, Element element) {
      element.opacity = this.targetOpacity * (float)progress;
   }

   public void init(Element element) {
      this.targetOpacity = element.opacity;
      element.opacity = 0.0F;
   }
}
