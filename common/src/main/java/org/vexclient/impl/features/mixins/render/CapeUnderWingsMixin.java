package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.cosmetics.CosmeticHolder;
import org.vexclient.impl.cosmetics.CosmeticModels;

/**
 * No cape while wings are on: wings and a cape would grow out of each other. This covers every cape, the
 * player's own (Minecraft's) and VexClient's; only the cape is hidden, so an elytra still looks the same.
 */
@Mixin(CapeLayer.class)
public abstract class CapeUnderWingsMixin {
   @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), cancellable = true)
   private void vex$noCapeUnderWings(PoseStack poseStack, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot, CallbackInfo ci) {
      if (state instanceof CosmeticHolder holder && CosmeticModels.get(holder.vex$wings()) != null) {
         ci.cancel();
      }
   }
}
