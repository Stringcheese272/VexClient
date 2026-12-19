package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.vexclient.mod.mods.BlockHighlightMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Block Highlight: adds the fill while Minecraft collects the frame's debug shapes (it does this every frame). */
@Mixin(DebugRenderer.class)
public abstract class BlockHighlightFillMixin {
   @Inject(method = "emitGizmos", at = @At("HEAD"))
   private void vex$blockFill(Frustum frustum, double camX, double camY, double camZ, float partialTick, CallbackInfo ci) {
      BlockHighlightMod.emitFill();
      org.vexclient.mod.mods.LightOverlayMod.emit();
      org.vexclient.mod.mods.HeightOverlayMod.emit();
      org.vexclient.mod.mods.WaypointsMod.emit();
   }
}
