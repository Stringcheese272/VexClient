package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/** Crossbow Tweaks: a colored crossbow's tint list is swapped for a marked copy as it's queued for drawing. */
@Mixin(SubmitNodeCollection.class)
public abstract class CrossbowTintSubmitMixin {
   @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
   private int[] vex$markTints(int[] tints) {
      return CrossbowTweaksMod.markTints(tints);
   }
}
