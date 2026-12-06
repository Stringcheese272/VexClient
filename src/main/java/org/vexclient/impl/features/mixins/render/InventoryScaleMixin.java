package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.InventoryResizeMod;

/** Lays inventories out at the Inventory Resize GUI scale. */
@Mixin(Screen.class)
public class InventoryScaleMixin {
   @Inject(method = "init(II)V", at = @At("HEAD"), cancellable = true)
   private void vex$inventoryScale(int width, int height, CallbackInfo ci) {
      if (InventoryResizeMod.beforeInit((Screen)(Object)this)) {
         ci.cancel();
      }
   }
}
