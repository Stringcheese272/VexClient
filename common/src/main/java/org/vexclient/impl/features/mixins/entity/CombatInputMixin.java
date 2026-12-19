package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.vexclient.impl.features.CombatTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts mouse presses for the CPS HUD (only while playing, not in menus). */
@Mixin(MouseHandler.class)
public abstract class CombatInputMixin {
   @Inject(method = "onButton", at = @At("HEAD"))
   private void vex$countClick(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
      if (action == 1 && org.vexclient.impl.compat.McCompat.screen() == null) {
         CombatTracker.onClick(org.vexclient.impl.provider.Keys.mouseButtonToVex(info.button()));
      }
   }
}
