package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.impl.features.CrossbowQuads;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/**
 * Crossbow Tweaks (26.3): as a colored crossbow is queued for drawing, its faces are pointed at a
 * tint slot holding the charge color, so it's colored by any renderer (vanilla, Sodium...).
 */
@Mixin(SubmitNodeCollection.class)
public abstract class CrossbowTintSubmitMixin {
   @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
   private int[] vex$chargeTints(int[] tints) {
      return CrossbowTweaksMod.tintsFor(tints);
   }

   @ModifyVariable(method = "submitItem", at = @At("HEAD"), argsOnly = true)
   private ItemQuads vex$chargeQuads(ItemQuads quads) {
      return CrossbowTweaksMod.isTinting() ? CrossbowQuads.retint(quads) : quads;
   }
}
