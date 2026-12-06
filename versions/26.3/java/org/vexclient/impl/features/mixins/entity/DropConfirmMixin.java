package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.DropConfirmMod;

/** On 26.3 the drop key goes through MultiPlayerGameMode.dropItem: hold it back until Drop Confirm says yes. */
@Mixin(MultiPlayerGameMode.class)
public class DropConfirmMixin {
   @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
   private void vex$confirmDrop(LocalPlayer player, boolean fullStack, CallbackInfo ci) {
      if (!DropConfirmMod.allowDrop()) {
         ci.cancel();
      }
   }
}
