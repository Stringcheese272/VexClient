package org.vexclient.compat;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.vexclient.impl.mixins.TextureSamplerAccessor;

/**
 * How textures are sampled: smooth (linear) or sharp (nearest). From 1.21.11 Minecraft picks this per
 * draw; before that it was a setting on the texture itself, so older version folders have their own copy
 * of this class.
 */
public final class Tex {
   private Tex() {
   }

   /** A texture drawn clamped at its edges, smooth or sharp. */
   public static TextureSetup single(GpuTextureView view, boolean smooth) {
      return TextureSetup.singleTexture(view, clamp(smooth));
   }

   /** A texture drawn its own way, or smooth when asked. */
   public static TextureSetup single(AbstractTexture texture, boolean smooth) {
      return TextureSetup.singleTexture(texture.getTextureView(), smooth ? clamp(true) : texture.getSampler());
   }

   /** Two textures, both smooth and clamped (the glass effect's mask and backdrop). */
   public static TextureSetup smoothPair(GpuTextureView first, GpuTextureView second) {
      return TextureSetup.doubleTexture(first, clamp(true), second, clamp(true));
   }

   /** Binds a texture to a shader input, smooth and clamped. */
   public static void bindSmooth(RenderPass pass, String name, GpuTextureView view) {
      pass.bindTexture(name, view, clamp(true));
   }

   /** Makes a texture always draw smooth and wrap around (fonts, the enchant glint). */
   public static void smoothRepeat(AbstractTexture texture) {
      ((TextureSamplerAccessor)texture).vex$setSampler(RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
   }

   private static GpuSampler clamp(boolean smooth) {
      return RenderSystem.getSamplerCache().getClampToEdge(smooth ? FilterMode.LINEAR : FilterMode.NEAREST);
   }
}
