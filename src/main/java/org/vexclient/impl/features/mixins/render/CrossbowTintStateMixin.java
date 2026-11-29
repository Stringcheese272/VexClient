package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.CrossbowTintHolder;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/** Crossbow Tweaks: remembers an item's charge color, and marks its quads with it while it's submitted. */
@Mixin(ItemStackRenderState.class)
public abstract class CrossbowTintStateMixin implements CrossbowTintHolder {
   @Unique
   private int vex$tint;

   public void vex$setTint(int tint) {
      this.vex$tint = tint;
   }

   @Inject(method = "submit", at = @At("HEAD"))
   private void vex$beginTint(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
      CrossbowTweaksMod.beginSubmit(this.vex$tint);
   }

   @Inject(method = "submit", at = @At("RETURN"))
   private void vex$endTint(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
      CrossbowTweaksMod.endSubmit();
   }
}
