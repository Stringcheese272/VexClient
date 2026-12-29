package org.vexclient.impl.mixins;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla font atlases (FontTexture) sample with NEAREST filtering, which is right for the pixel font
 * but makes high-resolution TTF glyphs lose thin strokes when drawn scaled down. Vex's own fonts
 * get LINEAR filtering instead. This copy is for Minecraft 26.4, where the sampler is chosen when
 * the font texture is made.
 */
@Mixin(FontTexture.class)
public abstract class FontTextureMixin {
   @Shadow
   @Final
   private Identifier textureId;
   @Shadow
   @Final
   private TextureResources texture;

   private boolean vex$isVexFont() {
      return this.textureId != null && this.textureId.getNamespace().equals("vexclient");
   }

   @ModifyArg(
      method = "<init>",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureResources;<init>(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;Ljava/util/function/IntUnaryOperator;)V"),
      index = 2
   )
   private GpuSampler vex$useLinearFilter(GpuSampler sampler) {
      return this.vex$isVexFont() ? RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR) : sampler;
   }

   @Inject(method = "<init>", at = @At("TAIL"))
   private void vex$remember(CallbackInfo ci) {
      if (this.vex$isVexFont()) {
         org.vexclient.impl.ui.VexFontTextures.add(this.texture.textureView());
      }
   }
}
