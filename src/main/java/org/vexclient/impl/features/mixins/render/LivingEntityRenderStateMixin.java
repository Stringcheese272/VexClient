package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.vexclient.common.feature.EntityFeature;
import org.vexclient.impl.features.entity.HealthRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntityRenderState.class})
public class LivingEntityRenderStateMixin implements HealthRenderState {
   @Unique
   private float vex$health = 0.0F;
   @Unique
   private float vex$maxHealth = 1.0F;
   @Unique
   private EntityFeature.EntityType vex$entityType;

   public LivingEntityRenderStateMixin() {
      this.vex$entityType = EntityFeature.EntityType.OTHER;
   }

   public float vex$getHealth() {
      return this.vex$health;
   }

   public float vex$getMaxHealth() {
      return this.vex$maxHealth;
   }

   public void vex$setHealth(float health, float maxHealth) {
      this.vex$health = health;
      this.vex$maxHealth = maxHealth;
   }

   public EntityFeature.EntityType vex$getEntityType() {
      return this.vex$entityType;
   }

   public void vex$setEntityType(EntityFeature.EntityType type) {
      this.vex$entityType = type;
   }
}
