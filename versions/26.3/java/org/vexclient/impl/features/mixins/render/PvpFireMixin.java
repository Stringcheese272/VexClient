package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.vexclient.mod.mods.PvpVisualsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PvP Visuals, low fire: draws the burning overlay further down the screen. */
@Mixin(ScreenEffectRenderer.class)
public abstract class PvpFireMixin {
   @Inject(method = "submitFire", at = @At("HEAD"))
   private static void vex$lowerFire(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
      pose.pushPose();
      pose.translate(0.0F, -PvpVisualsMod.fireOffset(), 0.0F);
   }

   @Inject(method = "submitFire", at = @At("RETURN"))
   private static void vex$restoreFire(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
      pose.popPose();
   }
}
