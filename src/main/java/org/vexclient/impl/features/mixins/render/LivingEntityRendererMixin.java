package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.vexclient.common.feature.EntityFeature;
import org.vexclient.impl.features.entity.EntityFeatureImpl;
import org.vexclient.impl.features.entity.HealthRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LivingEntityRenderer.class})
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState> {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")}
   )
   private void vex$captureHealth(T entity, S state, float tickDelta, CallbackInfo ci) {
      if (state instanceof HealthRenderState hrs) {
         hrs.vex$setHealth(entity.getHealth(), entity.getMaxHealth());
         EntityFeature.EntityType type;
         if (entity instanceof Player) {
            type = EntityFeature.EntityType.PLAYER;
         } else if (entity instanceof Monster) {
            type = EntityFeature.EntityType.HOSTILE;
         } else if (entity instanceof AgeableMob) {
            type = EntityFeature.EntityType.PASSIVE;
         } else {
            type = EntityFeature.EntityType.OTHER;
         }

         hrs.vex$setEntityType(type);

      }
   }
}
