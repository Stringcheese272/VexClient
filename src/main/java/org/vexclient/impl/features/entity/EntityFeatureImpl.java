package org.vexclient.impl.features.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.vexclient.common.feature.EntityFeature;

public class EntityFeatureImpl implements EntityFeature {
   private final Minecraft mc;

   public EntityFeatureImpl(Minecraft mc) {
      this.mc = mc;
   }

   public boolean isTargetingLivingEntity() {
      HitResult target = this.mc.hitResult;
      if (target != null && target.getType() == Type.ENTITY) {
         Entity hit = ((EntityHitResult)target).getEntity();
         return hit instanceof LivingEntity;
      } else {
         return false;
      }
   }

   public static final class RenderStateEntityState implements EntityFeature.EntityState {
      private final String customName;
      private final HealthRenderState hrs;

      public RenderStateEntityState(String customName, HealthRenderState hrs) {
         this.customName = customName;
         this.hrs = hrs;
      }

      public String getCustomName() {
         return this.customName;
      }

      public float getHealth() {
         return this.hrs.vex$getHealth();
      }

      public float getMaxHealth() {
         return this.hrs.vex$getMaxHealth();
      }

      public EntityFeature.EntityType getEntityType() {
         return this.hrs.vex$getEntityType();
      }
   }
}
