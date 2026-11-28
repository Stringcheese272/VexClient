package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import org.vexclient.common.feature.RenderFeature;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.CurveProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.anim.Animation;

public class FreelookMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty toggle = Property.bool(true);
   private static final KeybindingProperty freelookKey = Property.keybinding(72);
   public static final FloatProperty zoomLevel = Property.floatProp(2.0F).range(1.0F, 5.0F, 0.1F).unit("×");
   public static final IntProperty zoomInDuration = Property.integer(500).range(0, 2000, 50).unit("ms");
   public static final IntProperty zoomOutDuration = Property.integer(300).range(0, 2000, 50).unit("ms");
   public static final CurveProperty curve = Property.curve(1);
   private static boolean isFreeLooking = false;
   private static boolean targetFreeLook = false;
   private static boolean wasFirstPerson = false;
   private static long animationStartTime = System.currentTimeMillis();

   public FreelookMod() {
      super((new ModSpec("Freelook", "freelook")).description("Look around freely without moving your character").tags("Utility").version("v0.3.1").requires(Providers.feature::render), enabled.named("Enabled"), toggle.named("Toggle freelook").description("Press the key once instead of holding it"), freelookKey.named("Freelook Keybinding").description("The key that starts freelook"), zoomLevel.named("Zoom Level").description("Zoom when freelook starts in first person"), zoomInDuration.named("Zoom In Duration").description("How long that zoom takes to ease in"), zoomOutDuration.named("Zoom Out Duration").description("How long that zoom takes to ease out"), curve.named("Curve").description("Easing of the zoom"));
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e && isFreeLooking) {
         this.stopFreelook();
      }

   }

   public void tick() {
      this.handleInput();
      restoreFirstPersonIfDone();
   }

   /** Switches back to first person as soon as the zoom-back animation has finished. */
   private static void restoreFirstPersonIfDone() {
      if (!isFreeLooking && wasFirstPerson && getProgress() <= 0.0F) {
         Providers.feature.render().setFirstPerson();
         wasFirstPerson = false;
      }
   }

   private void handleInput() {
      if (toggle.value) {
         if (freelookKey.wasKeyPressed()) {
            targetFreeLook = !targetFreeLook;
            this.toggleFreelookState(targetFreeLook);
         }
      } else {
         boolean isDown = freelookKey.isKeyPressed();
         if (isDown != targetFreeLook) {
            targetFreeLook = isDown;
            this.toggleFreelookState(targetFreeLook);
         }
      }

   }

   private void toggleFreelookState(boolean active) {
      if (active) {
         this.startFreelook();
      } else {
         this.stopFreelook();
      }

   }

   private void startFreelook() {
      if (isFreeLooking) {
         return;
      }

      RenderFeature render = Providers.feature.render();
      float progress = getProgress();
      // If we are still animating back from a previous freelook, we are only in third person
      // because of freelook, so keep remembering that the player started in first person.
      if (!wasFirstPerson) {
         wasFirstPerson = render.isFirstPerson();
      }

      render.setThirdPersonBack();
      isFreeLooking = true;
      // Continue the zoom from where it currently is instead of restarting it.
      animationStartTime = System.currentTimeMillis() - (long)(progress * (float)zoomInDuration.value);
   }

   private void stopFreelook() {
      if (isFreeLooking) {
         float progress = getProgress();
         isFreeLooking = false;
         animationStartTime = System.currentTimeMillis() - (long)((1.0F - progress) * (float)zoomOutDuration.value);
      }

   }

   private static float getProgress() {
      if (!wasFirstPerson) {
         return 0.0F;
      } else {
         int duration = isFreeLooking ? zoomInDuration.value : zoomOutDuration.value;
         if (duration <= 0) {
            return isFreeLooking ? 1.0F : 0.0F;
         }

         long now = System.currentTimeMillis();
         float rawProgress = (float)(now - animationStartTime) / (float)duration;
         return isFreeLooking ? clamp(rawProgress, 0.0F, 1.0F) : clamp(1.0F - rawProgress, 0.0F, 1.0F);
      }
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   public static boolean isFreeLooking() {
      // Called every frame by the camera, so first person is restored on the same frame the
      // animation ends instead of on the next tick (which showed a brief third-person flash).
      restoreFirstPersonIfDone();
      return isFreeLooking || getProgress() > 0.0F;
   }

   public static boolean shouldZoomOut() {
      return enabled.value && wasFirstPerson && isFreeLooking();
   }

   public static float getZoomLevel() {
      float progress = getProgress();
      Function<Double, Double> curveFn = Animation.getCurve(curve.value);
      double curved = (Double)curveFn.apply((double)progress);
      return zoomLevel.value - (float)curved * (zoomLevel.value - 1.0F);
   }
}
