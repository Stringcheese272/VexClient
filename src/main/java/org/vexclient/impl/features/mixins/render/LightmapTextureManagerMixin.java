package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.vexclient.mod.mods.FullbrightMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({LightmapRenderStateExtractor.class})
public class LightmapTextureManagerMixin {
   @ModifyExpressionValue(
      method = {"extract"},
      at = {@At(
   value = "INVOKE",
   target = "Ljava/lang/Math;max(FF)F",
   ordinal = 0
)}
   )
   private float modifyGamma(float original) {
      return FullbrightMod.shouldOverrideBrightness() ? FullbrightMod.getBrightnessValue() : original;
   }
}
