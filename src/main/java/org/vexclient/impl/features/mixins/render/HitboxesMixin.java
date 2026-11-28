package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import org.vexclient.mod.mods.HitboxesMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hitboxes: draws each entity's hitbox the module's way instead of vanilla's. */
@Mixin(EntityHitboxDebugRenderer.class)
public abstract class HitboxesMixin {
   @Inject(method = "showHitboxes", at = @At("HEAD"), cancellable = true)
   private void vex$customHitbox(Entity entity, float partialTick, boolean serverEntity, CallbackInfo ci) {
      if (HitboxesMod.isActive()) {
         if (!serverEntity) {
            HitboxesMod.draw(entity, partialTick);
         }
         ci.cancel();
      }
   }
}
