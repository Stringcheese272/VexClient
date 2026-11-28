package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.vexclient.impl.features.ragdoll.Ragdolls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Ragdoll: right after a model is posed for drawing, makes it limp if it's a ragdoll. */
@Mixin(ModelFeatureRenderer.class)
public abstract class RagdollPoseMixin {
   @WrapOperation(method = {"renderModel", "prepareModel"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V"))
   private void vex$ragdollPose(Model<?> model, Object state, Operation<Void> original) {
      original.call(model, state);
      Ragdolls.pose(model, state);
   }
}
