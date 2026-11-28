package org.vexclient.mod.mods;

import java.util.function.Function;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.CurveProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.anim.Animation;

public class ZoomMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty toggle = Property.bool(false);
   public static final KeybindingProperty zoomKey = Property.keybinding(67);
   public static final FloatProperty zoomLevel = Property.floatProp(3.0F).range(1.0F, 10.0F, 0.5F).unit("×");
   public static final BoolProperty scrollZoom = Property.bool(true);
   public static final FloatProperty scrollStep = Property.floatProp(1.25F).range(1.05F, 2.0F, 0.05F).unit("×");
   public static final FloatProperty zoomSensitivity = Property.floatProp(1.0F).range(0.1F, 2.0F, 0.05F).unit("×");
   public static final IntProperty zoomInDuration = Property.integer(700).range(0, 2000, 50).unit("ms");
   public static final IntProperty zoomOutDuration = Property.integer(300).range(0, 2000, 50).unit("ms");
   public static final CurveProperty curve = Property.curve(1);
   private static final float MIN_ZOOM = 1.0F;
   /** Effectively unlimited; only here because the camera breaks down at absurdly tiny FOVs. */
   private static final float MAX_ZOOM = 100000.0F;
   public static boolean isZooming = false;
   private static float progress = 0.0F;
   private static long lastTime = System.currentTimeMillis();
   private static boolean lastTarget = false;
   /** Extra zoom from scrolling, multiplied onto the configured zoom level. Never below 1 (the Zoom Level). */
   private static float scrollTarget = 1.0F;
   /** Smoothed value of scrollTarget that is actually applied. */
   private static float scrollMultiplier = 1.0F;
   /** How quickly scroll zoom catches up to its target (higher is snappier). */
   private static final float SCROLL_SMOOTHING = 14.0F;
   private static float currentZoom = 1.0F;
   private static float currentCurved = 0.0F;

   public ZoomMod() {
      super((new ModSpec("Zoom", "zoom")).description("Zoom in for a closer view").tags("Utility").version("v0.3.0"),
         enabled.named("Enabled"),
         toggle.named("Toggle zoom").description("Press the key once instead of holding it"),
         zoomKey.named("Zoom Keybinding").description("The key that zooms in"),
         zoomLevel.named("Zoom Level").description("How far the camera zooms in"),
         scrollZoom.named("Scroll to Zoom").description("Use the mouse wheel to zoom further in or out while zooming"),
         scrollStep.named("Scroll Step").description("How much each scroll notch changes the zoom"),
         zoomSensitivity.named("Zoom Sensitivity").description("Mouse sensitivity while zoomed. 1× slows the camera to match the zoom level"),
         zoomInDuration.named("Zoom In Duration").description("How long zooming in takes"),
         zoomOutDuration.named("Zoom Out Duration").description("How long zooming back out takes"),
         curve.named("Curve").description("Easing of the zoom"));
   }

   public void tick() {
      boolean wasZooming = isZooming;
      if (toggle.value) {
         if (zoomKey.wasKeyPressed()) {
            isZooming = !isZooming;
         }
      } else {
         isZooming = zoomKey.isKeyPressed();
      }

      if (isZooming && !wasZooming) {
         scrollTarget = 1.0F;
         scrollMultiplier = 1.0F;
      }

   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e) {
         isZooming = false;
      }

   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public static boolean shouldZoom() {
      return enabled.value && (isZooming || progress > 0.0F);
   }

   public static int getZoomDuration() {
      return isZooming ? zoomInDuration.value : zoomOutDuration.value;
   }

   private static float getTargetZoom() {
      return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoomLevel.value * scrollMultiplier));
   }

   /**
    * Handles a mouse wheel scroll.
    * @return true if the scroll was used for zooming (and should not change the hotbar slot)
    */
   public static boolean onScroll(double vertical) {
      if (!enabled.value || !isZooming || !scrollZoom.value || vertical == 0.0) {
         return false;
      }

      float step = vertical > 0.0 ? scrollStep.value : 1.0F / scrollStep.value;
      float maxMultiplier = MAX_ZOOM / Math.max(MIN_ZOOM, zoomLevel.value);
      // Scrolling out stops at the configured Zoom Level (multiplier 1).
      scrollTarget = Math.max(1.0F, Math.min(maxMultiplier, scrollTarget * step));
      return true;
   }

   public static float getZoomLevel() {
      if (isZooming != lastTarget) {
         lastTime = System.currentTimeMillis();
         lastTarget = isZooming;
      }

      long now = System.currentTimeMillis();
      long elapsedMs = now - lastTime;
      int duration = getZoomDuration();
      float delta = duration <= 0 ? 1.0F : (float)elapsedMs / (float)duration;
      lastTime = now;
      // Ease the scroll zoom toward its target each frame, in log space so zooming in and out feel even.
      float t = 1.0F - (float)Math.exp((double)(-SCROLL_SMOOTHING * (float)elapsedMs / 1000.0F));
      double logCurrent = Math.log((double)scrollMultiplier);
      double logTarget = Math.log((double)scrollTarget);
      scrollMultiplier = (float)Math.exp(logCurrent + (logTarget - logCurrent) * (double)t);
      if (Math.abs(scrollMultiplier - scrollTarget) < 0.001F) {
         scrollMultiplier = scrollTarget;
      }
      if (isZooming) {
         progress = Math.min(1.0F, progress + delta);
      } else {
         progress = Math.max(0.0F, progress - delta);
      }

      Function<Double, Double> curveFn = Animation.getCurve(curve.value);
      currentCurved = (float)(double)(Double)curveFn.apply((double)progress);
      currentZoom = 1.0F + currentCurved * (getTargetZoom() - 1.0F);
      return currentZoom;
   }

   /** Multiplier for mouse look movement while zoomed (1 when not zooming). */
   public static double getSensitivityMultiplier() {
      if (!shouldZoom() || currentZoom <= 0.0F) {
         return 1.0;
      }

      float userScale = 1.0F + (zoomSensitivity.value - 1.0F) * currentCurved;
      return (double)(userScale / currentZoom);
   }
}
