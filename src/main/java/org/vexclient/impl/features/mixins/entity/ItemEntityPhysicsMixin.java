package org.vexclient.impl.features.mixins.entity;

import net.minecraft.world.entity.item.ItemEntity;
import org.vexclient.impl.features.ItemPhysicsState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives every dropped item a tumble angle that survives between frames (Item Physics). */
@Mixin(ItemEntity.class)
public abstract class ItemEntityPhysicsMixin implements ItemPhysicsState {
   @Unique
   private float vex$tilt;
   @Unique
   private long vex$lastUpdate;

   @Override
   public float vex$getTilt() {
      return this.vex$tilt;
   }

   @Override
   public void vex$setTilt(float tilt) {
      this.vex$tilt = tilt;
   }

   @Override
   public long vex$getLastUpdate() {
      return this.vex$lastUpdate;
   }

   @Override
   public void vex$setLastUpdate(long nanos) {
      this.vex$lastUpdate = nanos;
   }
}
