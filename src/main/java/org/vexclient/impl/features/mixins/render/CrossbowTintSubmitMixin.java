package org.vexclient.impl.features.mixins.render;

import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.impl.features.CrossbowQuads;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/**
 * Crossbow Tweaks: as a colored crossbow is queued for drawing, its faces are pointed at a tint
 * slot holding the charge color, so it's colored by any renderer (vanilla, Sodium...).
 */
@Mixin(SubmitNodeCollection.class)
public abstract class CrossbowTintSubmitMixin {
   @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
   private int[] vex$chargeTints(int[] tints) {
      return CrossbowTweaksMod.tintsFor(tints);
   }

   @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
   private List<?> vex$chargeQuads(List<?> quads) {
      return CrossbowTweaksMod.isTinting() ? CrossbowQuads.retint(quads) : quads;
   }
}
