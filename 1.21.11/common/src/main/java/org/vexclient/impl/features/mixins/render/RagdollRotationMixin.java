package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.ragdoll.Ragdolls;

/** Ragdoll: no vanilla body turn or death tilt for ragdolls, and their parts placed before layers (armor, items) use them. */
@Mixin(LivingEntityRenderer.class)
public abstract class RagdollRotationMixin {
   @Shadow
   protected abstract void scale(LivingEntityRenderState state, PoseStack poseStack);

   @Inject(method = "setupRotations", at = @At("HEAD"), cancellable = true)
   private void vex$ragdollRotation(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale, CallbackInfo ci) {
      if (Ragdolls.rotate(state, pose, (stack) -> this.scale(state, stack))) {
         ci.cancel();
      }
   }

   @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Ljava/lang/Object;)V"))
   private void vex$ragdollLayersPose(EntityModel<?> model, Object state, Operation<Void> original) {
      original.call(model, state);
      Ragdolls.pose(model, state);
   }
}
