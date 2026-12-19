package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.compat.Shapes;
import org.vexclient.mod.mods.BlockHighlightMod;
import org.vexclient.mod.mods.HitboxesMod;

/**
 * Block Highlight, Light Overlay, Height Overlay, Waypoints and Hitboxes add their shapes here, in the
 * frame's see-through debug pass, and they're drawn straight away (1.21.10 and older).
 */
@Mixin(DebugRenderer.class)
public abstract class BlockHighlightFillMixin {
   @Inject(method = "render", at = @At("HEAD"))
   private void vex$shapes(PoseStack pose, Frustum frustum, MultiBufferSource.BufferSource buffers, double camX, double camY, double camZ, boolean translucent, CallbackInfo ci) {
      if (!translucent) {
         return;
      }
      BlockHighlightMod.emitFill();
      org.vexclient.mod.mods.LightOverlayMod.emit();
      org.vexclient.mod.mods.HeightOverlayMod.emit();
      org.vexclient.mod.mods.WaypointsMod.emit();
      Minecraft mc = Minecraft.getInstance();
      if (HitboxesMod.isActive() && mc.level != null && mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES) && !mc.showOnlyReducedInfo()) {
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         Entity camera = mc.getCameraEntity();
         boolean thirdPerson = mc.gameRenderer.getMainCamera().isDetached();
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.isInvisible() || (entity == camera && !thirdPerson)) {
               continue;
            }
            if (frustum.isVisible(entity.getBoundingBox().inflate(0.5))) {
               HitboxesMod.draw(entity, partialTick);
            }
         }
      }
      Shapes.draw(pose, buffers, camX, camY, camZ);
   }
}
