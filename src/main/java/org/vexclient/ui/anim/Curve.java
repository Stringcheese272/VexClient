package org.vexclient.ui.anim;

public class Curve {
   public static double easeOutCubic(double x) {
      return (double)1.0F - Math.pow((double)1.0F - x, (double)3.0F);
   }

   public static double easeInOutCubic(double x) {
      return x < (double)0.5F ? (double)4.0F * x * x * x : (double)1.0F - Math.pow((double)-2.0F * x + (double)2.0F, (double)3.0F) / (double)2.0F;
   }

   public static double easeInOutBack(double x) {
      double c1 = (double)2.5F;
      double c2 = c1 * 1.525;
      return x < (double)0.5F ? Math.pow((double)2.0F * x, (double)2.0F) * ((c2 + (double)1.0F) * (double)2.0F * x - c2) / (double)2.0F : (Math.pow((double)2.0F * x - (double)2.0F, (double)2.0F) * ((c2 + (double)1.0F) * ((double)2.0F * x - (double)2.0F) + c2) + (double)2.0F) / (double)2.0F;
   }
}
