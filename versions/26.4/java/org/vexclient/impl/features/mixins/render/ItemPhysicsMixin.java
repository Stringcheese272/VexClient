package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.vexclient.impl.features.ItemPhysicsState;
import org.vexclient.mod.mods.ItemPhysicsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item Physics: dropped items tumble end over end while they fly, then flop down onto their side
 * when they land. Flat items (thin front to back, like a totem or a sword) come to rest lying on
 * their face; blocks tip onto the nearest side. Each item keeps a fixed random heading.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemPhysicsMixin {
   private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
   private static final String EXTRACT = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V";
   /** Models thinner than this (front to back) are flat items; thicker ones are blocks. */
   private static final double FLAT_MAX_DEPTH = 0.1;
   /** Gap kept between the item and the ground so it doesn't flicker into the block below. */
   private static final float GROUND_GAP = 0.005F;
   /** Tumble speed in the air, degrees per second (each item varies a little around this). */
   private static final float AIR_SPIN = 540.0F;
   private static final float WATER_SPIN = 90.0F;
   /** How fast an item flops into its resting position after landing (higher is snappier). */
   private static final float SETTLE_RATE = 14.0F;

   private static boolean vex$isFlat(AABB box) {
      return box.maxZ - box.minZ <= FLAT_MAX_DEPTH;
   }

   /** Nearest angle the item can rest at: lying on its face for flat items, any side for blocks. */
   private static float vex$restingAngle(float tilt, boolean flat) {
      return flat ? Math.round((tilt - 90.0F) / 180.0F) * 180.0F + 90.0F : Math.round(tilt / 90.0F) * 90.0F;
   }

   /** Advances the tumble each frame and hands the angle to the render state. */
   @Inject(method = EXTRACT, at = @At("TAIL"))
   private void vex$updateTumble(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
      if (!ItemPhysicsMod.isActive()) {
         return;
      }

      ItemPhysicsState physics = (ItemPhysicsState)entity;
      boolean flat = vex$isFlat(state.item.getModelBoundingBox());
      long now = System.nanoTime();
      long last = physics.vex$getLastUpdate();
      float tilt = physics.vex$getTilt();

      if (last == 0L) {
         // First time we see it: items already lying around start at rest, thrown ones upright.
         tilt = entity.onGround() ? (flat ? 90.0F : 0.0F) : 0.0F;
      } else {
         float seconds = Math.min((now - last) / 1.0E9F, 0.1F);
         if (entity.onGround()) {
            float target = vex$restingAngle(tilt, flat);
            tilt += (target - tilt) * Math.min(1.0F, seconds * SETTLE_RATE);
            if (Math.abs(target - tilt) < 0.05F) {
               tilt = target;
            }
         } else {
            // Each item tumbles a bit differently, some forwards and some backwards.
            float speed = (entity.isInWater() ? WATER_SPIN : AIR_SPIN) * (0.8F + (state.seed & 63) / 160.0F);
            tilt += ((state.seed & 64) == 0 ? speed : -speed) * seconds;
         }
      }

      tilt = ((tilt % 360.0F) + 360.0F) % 360.0F;
      physics.vex$setTilt(tilt);
      physics.vex$setLastUpdate(now);
      ((ItemPhysicsState)state).vex$setTilt(tilt);
   }

   /** Replaces vanilla's bobbing offset: lift the item so its lowest point rests on the ground. */
   @Redirect(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
   private void vex$placeOnGround(PoseStack pose, float x, float y, float z, ItemEntityRenderState state, PoseStack poseArg, SubmitNodeCollector collector, CameraRenderState camera) {
      if (!ItemPhysicsMod.isActive()) {
         pose.translate(x, y, z);
         return;
      }

      AABB box = state.item.getModelBoundingBox();
      double tilt = Math.toRadians(((ItemPhysicsState)state).vex$getTilt());
      // Half of the rotated model's height: its height and thickness both lean into the vertical.
      double halfHeight = Math.abs(Math.cos(tilt)) * (box.maxY - box.minY) / 2.0 + Math.abs(Math.sin(tilt)) * (box.maxZ - box.minZ) / 2.0;
      pose.translate(0.0F, (float)halfHeight + GROUND_GAP, 0.0F);
   }

   /**
    * Replaces vanilla's spin: fixed random heading, then the tumble, around the model's centre.
    * 26.3 spins the item with PoseStack.rotate(Axis, angle) instead of a quaternion.
    */
   @Redirect(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V"))
   private void vex$tumble(PoseStack pose, Axis spinAxis, float spinDegrees, ItemEntityRenderState state, PoseStack poseArg, SubmitNodeCollector collector, CameraRenderState camera) {
      if (!ItemPhysicsMod.isActive()) {
         pose.rotate(spinAxis, spinDegrees);
         return;
      }

      AABB box = state.item.getModelBoundingBox();
      pose.rotate(Axis.YP, Math.floorMod(state.seed, 360));
      pose.rotate(Axis.XP, ((ItemPhysicsState)state).vex$getTilt());
      pose.translate(-(float)(box.minX + box.maxX) / 2.0F, -(float)(box.minY + box.maxY) / 2.0F, -(float)(box.minZ + box.maxZ) / 2.0F);
   }
}
