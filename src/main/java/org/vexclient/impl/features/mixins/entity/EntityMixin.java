package org.vexclient.impl.features.mixins.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import org.vexclient.impl.features.entity.CameraOverriddenEntity;
import org.vexclient.mod.mods.FreelookMod;
import org.vexclient.mod.mods.ZoomMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public class EntityMixin implements CameraOverriddenEntity {
   @Unique
   private float cameraPitch;
   @Unique
   private float cameraYaw;

   @Inject(
      method = {"turn"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void changeCameraLookDirection(double xDelta, double yDelta, CallbackInfo ci) {
      if (FreelookMod.isFreeLooking() && (Object)this instanceof LocalPlayer) {
         double pitchDelta = yDelta * 0.15;
         double yawDelta = xDelta * 0.15;
         this.cameraPitch = Mth.clamp(this.cameraPitch + (float)pitchDelta, -90.0F, 90.0F);
         this.cameraYaw += (float)yawDelta;
         ci.cancel();
      }

   }

   @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private double vex$zoomSensitivityX(double xDelta) {
      return (Object)this instanceof LocalPlayer ? xDelta * ZoomMod.getSensitivityMultiplier() : xDelta;
   }

   @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
   private double vex$zoomSensitivityY(double yDelta) {
      return (Object)this instanceof LocalPlayer ? yDelta * ZoomMod.getSensitivityMultiplier() : yDelta;
   }

   @Unique
   public float freelook$getCameraPitch() {
      return this.cameraPitch;
   }

   @Unique
   public float freelook$getCameraYaw() {
      return this.cameraYaw;
   }

   @Unique
   public void freelook$setCameraPitch(float pitch) {
      this.cameraPitch = pitch;
   }

   @Unique
   public void freelook$setCameraYaw(float yaw) {
      this.cameraYaw = yaw;
   }
}
