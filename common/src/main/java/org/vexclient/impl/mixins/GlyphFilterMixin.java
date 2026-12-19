package org.vexclient.impl.mixins;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.vexclient.impl.ui.VexFontTextures;

/**
 * GUI text always samples glyph atlases with NEAREST filtering, whatever the font texture says.
 * That suits the pixel font, but VexClient's smooth TTF fonts lose thin strokes (l, i, t) when
 * drawn small. Glyphs from Vex's own fonts get LINEAR filtering here instead.
 */
@Mixin(GlyphRenderState.class)
public class GlyphFilterMixin {
   @ModifyArg(
      method = "textureSetup",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/TextureSetup;singleTextureWithLightmap(Lcom/mojang/blaze3d/textures/GpuTextureView;Lcom/mojang/blaze3d/textures/GpuSampler;)Lnet/minecraft/client/gui/render/TextureSetup;"),
      index = 1
   )
   private GpuSampler vex$smoothVexFonts(GpuTextureView view, GpuSampler sampler) {
      return VexFontTextures.contains(view) ? RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR) : sampler;
   }
}
