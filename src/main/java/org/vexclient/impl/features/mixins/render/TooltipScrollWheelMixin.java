package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.ScrollableTooltipsMod;

/** Scrollable Tooltips: the wheel scrolls a long tooltip instead of the menu under it. */
@Mixin(MouseHandler.class)
public class TooltipScrollWheelMixin {
   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void vex$scrollTooltip(long window, double xOffset, double yOffset, CallbackInfo ci) {
      if (org.vexclient.impl.ui.Screens.current() != null && ScrollableTooltipsMod.scroll(yOffset)) {
         ci.cancel();
      }
   }
}
