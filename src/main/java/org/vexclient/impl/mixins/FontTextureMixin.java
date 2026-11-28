package org.vexclient.impl.mixins;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla font atlases (FontTexture) sample with NEAREST filtering, which is right for the pixel font
 * but makes high-resolution TTF glyphs lose thin strokes when drawn scaled down. Vex's own fonts
 * get LINEAR filtering instead.
 */
@Mixin(FontTexture.class)
public abstract class FontTextureMixin extends AbstractTexture {
   @Inject(method = "<init>", at = @At("TAIL"))
   private void vex$useLinearFilter(Supplier<String> label, GlyphRenderTypes renderTypes, boolean colored, CallbackInfo ci) {
      String name = label.get();
      if (name != null && name.startsWith("vexclient:")) {
         this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
         org.vexclient.impl.ui.VexFontTextures.add(this.textureView);
      }
   }
}
