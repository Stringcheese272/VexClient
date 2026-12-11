package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.Projection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.mod.mods.StretchResMod;

/** Stretch Res: draws the world (and hand) at another screen shape, stretched to the window. */
@Mixin(Projection.class)
public class StretchResMixin {
   // setupPerspective(near, far, fov, width, height): widen or narrow the width to the chosen shape.
   @ModifyVariable(method = "setupPerspective", at = @At("HEAD"), argsOnly = true, ordinal = 3)
   private float vex$stretch(float width, float near, float far, float fov, float w, float height) {
      return height <= 0 ? width : StretchResMod.aspect(width / height) * height;
   }
}
