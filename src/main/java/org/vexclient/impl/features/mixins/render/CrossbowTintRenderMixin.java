package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/** Crossbow Tweaks: multiplies each face of a colored crossbow by its charge color. */
@Mixin(ItemFeatureRenderer.class)
public abstract class CrossbowTintRenderMixin {
   @ModifyReturnValue(method = "getLayerColorSafe([ILnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;)I", at = @At("RETURN"))
   private static int vex$chargeColor(int color, @Local(argsOnly = true) int[] tints) {
      return CrossbowTweaksMod.applyTint(tints, color);
   }
}
