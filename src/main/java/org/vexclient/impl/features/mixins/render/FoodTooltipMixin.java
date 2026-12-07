package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.impl.features.SaturationTooltip;
import org.vexclient.mod.mods.SaturationMod;

/** Saturation: turns the food line Saturation adds to a tooltip into its icons. */
@Mixin(ClientTooltipComponent.class)
public interface FoodTooltipMixin {
   @Inject(method = "create(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;", at = @At("HEAD"), cancellable = true)
   private static void vex$foodIcons(FormattedCharSequence text, CallbackInfoReturnable<ClientTooltipComponent> cir) {
      if (text instanceof SaturationMod.FoodLine line) {
         cir.setReturnValue(new SaturationTooltip(line));
      }
   }
}
