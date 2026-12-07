package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.LyricsMod;

/** Lyrics: draws the lyric lines into the world after the entities. */
@Mixin(LevelRenderer.class)
public class LyricsWorldMixin {
   @Inject(method = "submitEntities", at = @At("TAIL"))
   private void vex$lyrics(PoseStack pose, LevelRenderState state, SubmitNodeCollector collector, CallbackInfo ci) {
      LyricsMod.submit(pose, collector, state.cameraRenderState.pos, state.cameraRenderState.orientation);
   }
}
