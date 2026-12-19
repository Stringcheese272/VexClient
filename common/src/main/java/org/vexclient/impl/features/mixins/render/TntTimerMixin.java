package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.vexclient.mod.mods.TntTimerMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TNT Timer: draws the fuse time above lit TNT, facing the camera. */
@Mixin(TntRenderer.class)
public abstract class TntTimerMixin {
   /** Same scale Minecraft uses for nametags. */
   private static final float TEXT_SCALE = 0.025F;
   private static final int FULL_BRIGHT = 15728880;

   @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/TntRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("TAIL"))
   private void vex$drawTimer(TntRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
      if (!TntTimerMod.isActive() || state.fuseRemainingInTicks <= 0.0F) {
         return;
      }

      Font font = Minecraft.getInstance().font;
      FormattedCharSequence text = Component.literal(TntTimerMod.text(state.fuseRemainingInTicks)).getVisualOrderText();
      float scale = TEXT_SCALE * TntTimerMod.size();

      pose.pushPose();
      // Just above the block, then turned to face the camera like a nametag.
      pose.translate(0.0F, 1.25F + 0.1F * TntTimerMod.size(), 0.0F);
      pose.mulPose(camera.orientation);
      pose.scale(scale, -scale, scale);
      float x = -font.width(text) / 2.0F;
      Font.DisplayMode mode = TntTimerMod.throughWalls() ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;
      collector.submitText(pose, x, 0.0F, text, false, mode, FULL_BRIGHT, TntTimerMod.color(state.fuseRemainingInTicks), TntTimerMod.backgroundColor(), 0);
      pose.popPose();
   }
}
