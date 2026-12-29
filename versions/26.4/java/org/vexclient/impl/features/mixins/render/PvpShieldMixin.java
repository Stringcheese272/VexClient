package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.vexclient.mod.mods.PvpVisualsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PvP Visuals, low shield: after a hand is placed on screen, push it down if it's holding a shield. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class PvpShieldMixin {
   @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
   private void vex$lowShield(PoseStack pose, HumanoidArm arm, float equipProgress, CallbackInfo ci) {
      float offset = PvpVisualsMod.shieldOffset(arm);
      if (offset > 0.0F) {
         pose.translate(0.0F, -offset, 0.0F);
      }
      // Crossbow Tweaks: crossbow size.
      float scale = org.vexclient.mod.mods.CrossbowTweaksMod.handScale(arm);
      if (scale != 1.0F) {
         pose.scale(scale, scale, scale);
      }
   }
}
