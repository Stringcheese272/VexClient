package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.vexclient.mod.mods.StretchResMod;

/** Stretch Res: draws the world (and hand) at another screen shape, stretched to the window. */
@Mixin(GameRenderer.class)
public class StretchResMixin {
   @ModifyArg(method = "getProjectionMatrix", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;"), index = 1)
   private float vex$stretch(float aspect) {
      return StretchResMod.aspect(aspect);
   }
}
