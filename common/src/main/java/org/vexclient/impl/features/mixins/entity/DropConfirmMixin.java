package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.DropConfirmMod;

/** The drop key goes through LocalPlayer.drop: hold it back until Drop Confirm says yes. */
@Mixin(LocalPlayer.class)
public class DropConfirmMixin {
   @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
   private void vex$confirmDrop(boolean fullStack, CallbackInfoReturnable<Boolean> cir) {
      if (!DropConfirmMod.allowDrop()) {
         cir.setReturnValue(false);
      }
   }
}
