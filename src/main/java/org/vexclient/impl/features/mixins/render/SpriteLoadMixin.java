package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.TextureTweaks;

/** PvP Visuals' Low fire: squashes the fire textures as they load. */
@Mixin(SpriteContents.class)
public class SpriteLoadMixin {
   @Inject(method = "<init>*", at = @At("RETURN"))
   private void vex$tweak(CallbackInfo ci) {
      TextureTweaks.loaded((SpriteContents)(Object)this);
   }
}
