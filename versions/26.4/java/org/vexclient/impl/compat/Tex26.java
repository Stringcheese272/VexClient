package org.vexclient.impl.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuSampler;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Textures made from images, for Minecraft 26.4. 26.4 dropped DynamicTexture: an image becomes
 * TextureResources, registered through an ExternalTextureProvider. The texture manager doesn't free
 * those when they're released, so this keeps them and frees them itself. Render thread only.
 */
public final class Tex26 {
   private static final Map<Identifier, TextureResources> OWN = new HashMap<>();

   private Tex26() {
   }

   /** Uploads the image as the texture for id (replacing an earlier one of ours) and closes the image. */
   public static TextureResources register(Identifier id, NativeImage image, @Nullable GpuSampler sampler) {
      TextureResources res;
      try (image) {
         res = sampler == null ? TextureResources.from2dImage(id::toString, image) : TextureResources.from2dImage(id::toString, image, sampler);
      }
      return put(id, res);
   }

   /** Registers already-made resources for id; they're freed when released or replaced. */
   public static TextureResources put(Identifier id, TextureResources res) {
      Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(res));
      TextureResources old = OWN.put(id, res);
      if (old != null && old != res) {
         old.close();
      }
      return res;
   }

   /** Whether id still shows our resources (a resource reload puts vanilla's back). */
   public static boolean isOurs(Identifier id) {
      TextureResources res = OWN.get(id);
      return res != null && Minecraft.getInstance().getTextureManager().getTexture(id) == res;
   }

   public static void release(Identifier id) {
      Minecraft.getInstance().getTextureManager().release(id);
      TextureResources res = OWN.remove(id);
      if (res != null) {
         res.close();
      }
   }
}
