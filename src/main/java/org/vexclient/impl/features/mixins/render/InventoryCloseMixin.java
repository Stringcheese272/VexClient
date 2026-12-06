package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.InventoryResizeMod;

/** Puts the normal GUI scale back as an inventory closes, before the next frame. */
@Mixin(AbstractContainerScreen.class)
public class InventoryCloseMixin {
   @Inject(method = "removed()V", at = @At("TAIL"))
   private void vex$restoreScale(CallbackInfo ci) {
      InventoryResizeMod.restore();
   }
}
