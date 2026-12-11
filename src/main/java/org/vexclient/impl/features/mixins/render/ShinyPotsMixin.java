package org.vexclient.impl.features.mixins.render;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.ShinyPotsMod;

/** Shiny Pots: potions get the enchantment glint. */
@Mixin(ItemStack.class)
public class ShinyPotsMixin {
   @Inject(method = "hasFoil", at = @At("RETURN"), cancellable = true)
   private void vex$shinyPots(CallbackInfoReturnable<Boolean> cir) {
      if (!cir.getReturnValue() && ShinyPotsMod.shines((ItemStack)(Object)this)) {
         cir.setReturnValue(true);
      }
   }
}
