package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.RenderPipelines;
import org.vexclient.impl.features.sky.SkyBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skys: draws the sky cube at the player's field of view so it lines up with the world, and with
 * Skys' own pipeline, which keeps the cube behind everything already drawn.
 */
@Mixin(CubeMap.class)
public abstract class SkyCubeFovMixin {
   @ModifyConstant(method = "render", constant = @Constant(floatValue = 85.0F))
   private float vex$skyFov(float panoramaFov) {
      return SkyBox.drawing() ? SkyBox.fov() : panoramaFov;
   }

   /** Hands the sky shader its animation data once the cube's turn is set up. */
   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;rotateY(F)Lorg/joml/Matrix4f;", shift = At.Shift.AFTER, remap = false))
   private void vex$skyAnimation(CallbackInfo ci) {
      if (SkyBox.drawing()) {
         SkyBox.encode(com.mojang.blaze3d.systems.RenderSystem.getModelViewStack());
      }
   }

   @Redirect(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/RenderPipelines;PANORAMA:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
   private RenderPipeline vex$skyPipeline() {
      return SkyBox.drawing() ? SkyBox.pipeline() : RenderPipelines.PANORAMA;
   }
}
