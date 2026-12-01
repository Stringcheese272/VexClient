package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.PvpVisualsMod;

/** PvP Visuals: mutes explosion and totem pop sounds when those switches are on. */
@Mixin(SoundManager.class)
public abstract class PvpSoundMixin {
   @Inject(method = "play", at = @At("HEAD"), cancellable = true)
   private void vex$mutePlay(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
      if (PvpVisualsMod.muteSound(sound.getIdentifier())) {
         cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
      }
   }

   /** Far-away explosions are played a little later, through here. */
   @Inject(method = "playDelayed", at = @At("HEAD"), cancellable = true)
   private void vex$muteDelayed(SoundInstance sound, int delay, CallbackInfo ci) {
      if (PvpVisualsMod.muteSound(sound.getIdentifier())) {
         ci.cancel();
      }
   }
}
