package org.vexclient.common.feature;

public interface EntityFeature {
   boolean isTargetingLivingEntity();

   public static enum EntityType {
      PLAYER,
      HOSTILE,
      PASSIVE,
      OTHER;

      // $FF: synthetic method
      private static EntityType[] $values() {
         return new EntityType[]{PLAYER, HOSTILE, PASSIVE, OTHER};
      }
   }

   public interface EntityState {
      String getCustomName();

      float getHealth();

      float getMaxHealth();

      EntityType getEntityType();
   }
}
