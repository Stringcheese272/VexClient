package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.vexclient.mod.mods.PvpVisualsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PvP Visuals, no pumpkin blur: skips the carved pumpkin's full-screen overlay. */
@Mixin(Gui.class)
public abstract class PvpPumpkinMixin {
   @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
   private void vex$noPumpkin(GuiGraphicsExtractor graphics, Identifier texture, float alpha, CallbackInfo ci) {
      if (PvpVisualsMod.hideOverlay(texture)) {
         ci.cancel();
      }
   }
}
