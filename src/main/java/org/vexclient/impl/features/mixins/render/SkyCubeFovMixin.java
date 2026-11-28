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

   @Redirect(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/RenderPipelines;PANORAMA:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
   private RenderPipeline vex$skyPipeline() {
      return SkyBox.drawing() ? SkyBox.pipeline() : RenderPipelines.PANORAMA;
   }
}
