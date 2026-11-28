package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.vexclient.impl.features.ItemPhysicsState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Carries a dropped item's tumble angle from the entity to the renderer (Item Physics). */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStatePhysicsMixin implements ItemPhysicsState {
   @Unique
   private float vex$tilt;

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
      return 0L;
   }

   @Override
   public void vex$setLastUpdate(long nanos) {
   }
}
