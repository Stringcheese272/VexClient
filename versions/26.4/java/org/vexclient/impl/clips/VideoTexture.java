package org.vexclient.impl.clips;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.impl.compat.Tex26;

/** A texture whose pixels are replaced every frame, for the clip player. This copy is for Minecraft 26.4. */
public final class VideoTexture {
   private static int count;
   private final int width;
   private final int height;
   private final IdentifierRef ref;
   private final Identifier id;
   private final NativeImage image;
   private final TextureResources texture;

   public VideoTexture(int width, int height) {
      this.width = width;
      this.height = height;
      this.ref = IdentifierRef.ofVex("clip_player/" + count++);
      this.id = (Identifier)(Object)this.ref;
      this.image = new NativeImage(NativeImage.Format.RGBA, width, height, true);
      this.texture = Tex26.put(this.id, TextureResources.from2dImage(() -> "VexClient clip player", this.image));
   }

   public IdentifierRef ref() {
      return this.ref;
   }

   /** New pixels: RGBA, top row first, exactly width × height. Render thread only. */
   public void upload(byte[] rgba) {
      MemoryUtil.memByteBuffer(this.image.getPointer(), this.width * this.height * 4).put(0, rgba, 0, this.width * this.height * 4);
      this.image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.texture.texture());
   }

   public void close() {
      Tex26.release(this.id);
      this.image.close();
   }
}
