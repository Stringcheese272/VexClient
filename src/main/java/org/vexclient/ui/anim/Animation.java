package org.vexclient.ui.anim;

import java.util.function.Function;
import org.vexclient.config.AnimationConfig;
import org.vexclient.ui.Element;

public abstract class Animation {
   public int duration;
   public int delay = 0;
   public Function<Double, Double> curve = Curve::easeInOutCubic;

   public static Function<Double, Double> getCurve(int curve) {
      switch (curve) {
         case 0 -> {
            return Curve::easeInOutCubic;
         }
         case 1 -> {
            return Curve::easeOutCubic;
         }
         case 2 -> {
            return Curve::easeInOutBack;
         }
         default -> {
            return Curve::easeOutCubic;
         }
      }
   }

   Animation(AnimationConfig config) {
      this.duration = config.duration.value;
      this.curve = getCurve(config.curve.value);
   }

   Animation(int duration) {
      this.duration = duration;
   }

   public abstract void tick(double var1, Element var3);

   public abstract void init(Element var1);
}
