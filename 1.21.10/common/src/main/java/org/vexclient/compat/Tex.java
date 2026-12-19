package org.vexclient.compat;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.AbstractTexture;

/**
 * How textures are sampled (1.21.10 and older): smooth or sharp is a setting on the texture itself, so
 * these set it before the texture is drawn.
 */
public final class Tex {
   private Tex() {
   }

   public static TextureSetup single(GpuTextureView view, boolean smooth) {
      set(view, smooth, true);
      return TextureSetup.singleTexture(view);
   }

   public static TextureSetup single(AbstractTexture texture, boolean smooth) {
      if (smooth) {
         set(texture.getTextureView(), true, true);
      }
      return TextureSetup.singleTexture(texture.getTextureView());
   }

   public static TextureSetup smoothPair(GpuTextureView first, GpuTextureView second) {
      set(first, true, true);
      set(second, true, true);
      return TextureSetup.doubleTexture(first, second);
   }

   public static void bindSmooth(RenderPass pass, String name, GpuTextureView view) {
      set(view, true, true);
      pass.bindSampler(name, view);
   }

   public static void smoothRepeat(AbstractTexture texture) {
      set(texture.getTextureView(), true, false);
   }

   private static void set(GpuTextureView view, boolean smooth, boolean clamp) {
      if (view != null) {
         view.texture().setTextureFilter(smooth ? FilterMode.LINEAR : FilterMode.NEAREST, false);
         view.texture().setAddressMode(clamp ? AddressMode.CLAMP_TO_EDGE : AddressMode.REPEAT);
      }
   }
}
