package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.vexclient.mod.mods.NametagsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Removes the dark box behind nametags when the Nametags mod's "Remove background" is on. */
@Mixin(NameTagFeatureRenderer.class)
public abstract class NametagBackgroundMixin {
   // Font.drawInBatch(Component, x, y, color, shadow, pose, buffers, displayMode, backgroundColor, light): index 8 is the background colour.
   @ModifyArg(
      method = "renderTranslucent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"
      ),
      index = 8
   )
   private int vex$removeNametagBackground(int backgroundColor) {
      return NametagsMod.hideBackground() ? 0 : backgroundColor;
   }
}
