package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.feature.HitboxFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.HitboxesMod;

/** Hitboxes (1.21.10 and older): vanilla's hitboxes are skipped; BlockHighlightFillMixin draws the module's. */
@Mixin(HitboxFeatureRenderer.class)
public abstract class HitboxesMixin {
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void vex$customHitbox(CallbackInfo ci) {
      if (HitboxesMod.isActive()) {
         ci.cancel();
      }
   }
}
