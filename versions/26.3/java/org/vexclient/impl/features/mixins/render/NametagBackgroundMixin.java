package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.vexclient.mod.mods.NametagsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Removes the dark box behind nametags when the Nametags mod's "Remove background" is on. */
@Mixin(TextFeatureRenderer.class)
public abstract class NametagBackgroundMixin {
   // Font.prepareText(text, x, y, color, shadow, includeEmpty, backgroundColor): index 6 is the background colour.
   @ModifyArg(
      method = "renderText", require = 1,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Font;prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"
      ),
      index = 6
   )
   private static int vex$removeNametagBackground(int backgroundColor) {
      return NametagsMod.hideBackground() ? 0 : backgroundColor;
   }
}
