package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/** Crossbow Tweaks: multiplies each face of a colored crossbow by its charge color. */
@Mixin(ItemRenderer.class)
public abstract class CrossbowTintRenderMixin {
   @WrapOperation(method = "renderQuadList", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFII)V"))
   private static void vex$chargeColor(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, float a, int light, int overlay, Operation<Void> original, @Local(argsOnly = true) int[] tints) {
      Integer tint = CrossbowTweaksMod.tintOf(tints);
      if (tint != null) {
         r *= ARGB.red(tint) / 255.0F;
         g *= ARGB.green(tint) / 255.0F;
         b *= ARGB.blue(tint) / 255.0F;
      }
      original.call(consumer, pose, quad, r, g, b, a, light, overlay);
   }
}
