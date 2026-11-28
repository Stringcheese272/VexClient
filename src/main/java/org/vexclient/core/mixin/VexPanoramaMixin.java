package org.vexclient.core.mixin;

import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Points Minecraft's own menu panorama at VexClient's textures (vexclient namespace)
 * instead of minecraft:textures/gui/title/background/panorama. Resource packs often
 * replace the minecraft panorama, which made vanilla menus show the pack's background
 * instead of VexClient's.
 */
@Mixin(GuiRenderer.class)
public class VexPanoramaMixin {
   @ModifyArg(
      method = "<init>",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/CubeMap;<init>(Lnet/minecraft/resources/Identifier;)V")
   )
   private Identifier vex$useVexPanorama(Identifier original) {
      return Identifier.fromNamespaceAndPath("vexclient", "textures/gui/title/background/panorama");
   }
}
