package org.vexclient.impl.features.mixins.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import org.vexclient.impl.features.entity.CameraOverriddenEntity;
import org.vexclient.mod.mods.FreelookMod;
import org.vexclient.core.VexClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class CameraMixin {
   @Unique
   boolean firstTime = true;

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(
      method = {"alignWithEntity"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/client/Camera;setRotation(FF)V",
   ordinal = 1,
   shift = Shift.AFTER
)}
   )
   public void lockRotation(float partialTick, CallbackInfo ci) {
      this.vex$lockRotation(((net.minecraft.client.Camera)(Object)this).entity());
   }

   @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
   private void vex$applyZoomFov(float partialTick, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
      cir.setReturnValue(org.vexclient.impl.features.render.ZoomFov.apply(org.vexclient.mod.mods.FovChangerMod.apply(cir.getReturnValue())));
   }

   @Unique
   private void vex$lockRotation(Entity cameraEntity) {
      if (FreelookMod.isFreeLooking() && cameraEntity instanceof LocalPlayer) {
         CameraOverriddenEntity cameraOverriddenEntity = (CameraOverriddenEntity)cameraEntity;
         if (this.firstTime && VexClient.client.player != null) {
            cameraOverriddenEntity.freelook$setCameraPitch(VexClient.client.player.getXRot());
            cameraOverriddenEntity.freelook$setCameraYaw(VexClient.client.player.getYRot());
            this.firstTime = false;
         }

         this.setRotation(cameraOverriddenEntity.freelook$getCameraYaw(), cameraOverriddenEntity.freelook$getCameraPitch());
      }

      if (!FreelookMod.isFreeLooking() && cameraEntity instanceof LocalPlayer) {
         this.firstTime = true;
      }

   }
}
