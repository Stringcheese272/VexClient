package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.CloudRenderer;
import org.vexclient.mod.mods.SkysMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tints or hides Minecraft's clouds to go with the custom sky. On 26.3 the color is set while the
 * clouds are prepared, and they're drawn later by render (or renderOit with Fabulous graphics).
 */
@Mixin(CloudRenderer.class)
public abstract class SkyCloudsMixin {
   @Inject(method = {
      "render(Lnet/minecraft/client/CloudStatus;Lcom/mojang/renderpearl/api/commands/RenderPass;)V",
      "renderOit"
   }, at = @At("HEAD"), cancellable = true)
   private void vex$hideClouds(CallbackInfo ci) {
      if (SkysMod.hideClouds()) {
         ci.cancel();
      }
   }

   @ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int vex$cloudColor(int color) {
      return SkysMod.cloudColor(color);
   }
}
