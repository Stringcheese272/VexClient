package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.vexclient.impl.features.ragdoll.RagdollHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Ragdoll: lets a render state remember which ragdoll it draws. */
@Mixin(EntityRenderState.class)
public abstract class RagdollStateMixin implements RagdollHolder {
   @Unique
   private Object vex$ragdoll;

   public Object vex$getRagdoll() {
      return this.vex$ragdoll;
   }

   public void vex$setRagdoll(Object ragdoll) {
      this.vex$ragdoll = ragdoll;
   }
}
