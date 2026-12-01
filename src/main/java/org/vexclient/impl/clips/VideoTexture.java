package org.vexclient.impl.clips;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
import org.vexclient.common.ref.asset.IdentifierRef;

/** A texture whose pixels are replaced every frame, for the clip player. */
public final class VideoTexture {
   private static int count;
   private final int width;
   private final int height;
   private final IdentifierRef ref;
   private final Identifier id;
   private final DynamicTexture texture;

   public VideoTexture(int width, int height) {
      this.width = width;
      this.height = height;
      this.ref = IdentifierRef.ofVex("clip_player/" + count++);
      this.id = (Identifier)(Object)this.ref;
      NativeImage image = new NativeImage(NativeImage.Format.RGBA, width, height, true);
      this.texture = new DynamicTexture(() -> "VexClient clip player", image);
      Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
   }

   public IdentifierRef ref() {
      return this.ref;
   }

   /** New pixels: RGBA, top row first, exactly width × height. Render thread only. */
   public void upload(byte[] rgba) {
      NativeImage image = this.texture.getPixels();
      if (image == null) {
         return;
      }
      MemoryUtil.memByteBuffer(image.getPointer(), this.width * this.height * 4).put(0, rgba, 0, this.width * this.height * 4);
      this.texture.upload();
   }

   public void close() {
      Minecraft.getInstance().getTextureManager().release(this.id);
   }
}
