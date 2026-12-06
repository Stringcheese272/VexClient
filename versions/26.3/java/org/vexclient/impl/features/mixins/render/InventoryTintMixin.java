package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.mod.mods.InventoryResizeMod;

/** Tints inventory backgrounds with the Inventory Resize color. */
@Mixin(GuiGraphicsExtractor.class)
public class InventoryTintMixin {
   @ModifyVariable(method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V", at = @At("HEAD"), argsOnly = true, ordinal = 4)
   private int vex$tint(int color, @Local(argsOnly = true) Identifier texture) {
      return InventoryResizeMod.tint(texture.getPath(), color);
   }
}
