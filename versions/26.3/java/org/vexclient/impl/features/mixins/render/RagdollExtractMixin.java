package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import org.vexclient.impl.features.ragdoll.Ragdolls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ragdoll: hides corpses that have a ragdoll, and adds the ragdolls to the entities drawn this
 * frame (prepared by Minecraft's own code, so they look exactly like the entity).
 */
@Mixin(LevelExtractor.class)
public abstract class RagdollExtractMixin {
   @Shadow
   private EntityRenderState extractEntity(Entity entity, float partialTick) {
      throw new AssertionError();
   }

   @Inject(method = "extractEntity", at = @At("RETURN"))
   private void vex$hideCorpse(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
      Ragdolls.onExtract(entity, cir.getReturnValue());
   }

   @Inject(method = "extractVisibleEntities", at = @At("TAIL"))
   private void vex$addRagdolls(Camera camera, Frustum frustum, DeltaTracker deltaTracker, LevelRenderState state, CallbackInfo ci) {
      state.entityRenderStates.addAll(Ragdolls.extractAll(this::extractEntity, deltaTracker.getGameTimeDeltaPartialTick(false)));
   }
}
