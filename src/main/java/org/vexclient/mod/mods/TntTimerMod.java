package org.vexclient.mod.mods;

import java.util.Locale;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Shows how long until lit TNT explodes, floating above it. */
public class TntTimerMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty decimals = Property.integer(1).range(0, 3);
   private static final BoolProperty showUnit = Property.bool(true);
   private static final ColorProperty textColor = Property.color(-1);
   private static final BoolProperty fadeToRed = Property.bool(true);
   private static final ColorProperty endColor = Property.color(0xFFFF4040);
   private static final ColorProperty backgroundColor = Property.color(0x40000000);
   private static final FloatProperty size = Property.floatProp(1.0F).range(0.5F, 3.0F, 0.1F).unit("×");
   private static final BoolProperty throughWalls = Property.bool(true);

   public TntTimerMod() {
      super((new ModSpec("TNT Timer", "tnttimer")).description("Shows how long until lit TNT explodes").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         decimals.named("Decimal places").description("How many digits after the decimal point"),
         showUnit.named("Show \"s\"").description("Add an \"s\" after the time"),
         textColor.named("Text color").description("Color of the time"),
         fadeToRed.named("Fade as it runs out").description("Blend toward the end color as the fuse runs out"),
         endColor.named("End color").description("Color just before it explodes"),
         backgroundColor.named("Background color").description("Fill behind the time"),
         size.named("Size").description("Size of the timer"),
         throughWalls.named("See through walls").description("Show the timer even when the TNT is behind blocks"));
   }

   public static boolean isActive() {
      return enabled.value;
   }

   public static float size() {
      return size.value;
   }

   public static boolean throughWalls() {
      return throughWalls.value;
   }

   public static int backgroundColor() {
      return backgroundColor.value;
   }

   /** The text for this many fuse ticks left, e.g. "2.4s". */
   public static String text(float fuseTicks) {
      float seconds = Math.max(0.0F, fuseTicks / 20.0F);
      String time = String.format(Locale.ROOT, "%." + decimals.value + "f", seconds);
      return showUnit.value ? time + "s" : time;
   }

   /** Text color, blended toward the end color as the fuse burns down (vanilla fuse is 80 ticks). */
   public static int color(float fuseTicks) {
      if (!fadeToRed.value) {
         return textColor.value;
      }
      float t = 1.0F - Math.max(0.0F, Math.min(1.0F, fuseTicks / 80.0F));
      return lerpColor(textColor.value, endColor.value, t);
   }

   private static int lerpColor(int from, int to, float t) {
      int a = lerp(from >>> 24, to >>> 24, t);
      int r = lerp(from >> 16 & 255, to >> 16 & 255, t);
      int g = lerp(from >> 8 & 255, to >> 8 & 255, t);
      int b = lerp(from & 255, to & 255, t);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int lerp(int a, int b, float t) {
      return Math.round(a + (b - a) * t);
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
