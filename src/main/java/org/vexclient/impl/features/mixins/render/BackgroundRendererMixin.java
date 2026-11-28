package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.fog.FogRenderer;
import org.vexclient.mod.mods.NoFogMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({FogRenderer.class})
public class BackgroundRendererMixin {
   @ModifyVariable(
      method = {"setupFog"},
      at = {@At("HEAD")},
      ordinal = 0,
      argsOnly = true
   )
   private static float modifyFogStart(float viewDistance) {
      return NoFogMod.isActive() ? viewDistance * 2.0F : viewDistance;
   }
}
