package org.vexclient.impl.features.entity;

import org.vexclient.common.feature.EntityFeature;

public interface HealthRenderState {
   float vex$getHealth();

   float vex$getMaxHealth();

   void vex$setHealth(float var1, float var2);

   EntityFeature.EntityType vex$getEntityType();

   void vex$setEntityType(EntityFeature.EntityType var1);
}
