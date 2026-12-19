package org.vexclient.impl.features.mixins.render;

import java.nio.ByteBuffer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.vexclient.mod.mods.FogCustomizerMod;

/** Fog Customizer and Clear Water: change the fog distances and color just before they go to the GPU. */
@Mixin(FogRenderer.class)
public class FogBufferMixin {
   @ModifyArgs(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
   private void vex$fog(Args args) {
      float[] fog = {args.get(3), args.get(4), args.get(5), args.get(6)};
      Vector4f color = args.get(2);
      FogCustomizerMod.apply(fog, color);
      args.set(3, fog[0]);
      args.set(4, fog[1]);
      args.set(5, fog[2]);
      args.set(6, fog[3]);
   }
}
