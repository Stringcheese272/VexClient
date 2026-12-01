package org.vexclient.impl.clips;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import org.vexclient.clips.ReplayBuffer;

/**
 * Copies each finished frame off the graphics card for the instant replay, the same way
 * Minecraft's screenshots do, but without waiting: a few buffers take turns, and each one is
 * read when the card says it's ready.
 */
public final class FrameGrabber {
   private static final int SLOTS = 3;
   /** MAP_READ | COPY_DST, as Minecraft's screenshot buffer uses. */
   private static final int USAGE = 9;
   private static final GpuBuffer[] buffers = new GpuBuffer[SLOTS];
   private static final boolean[] busy = new boolean[SLOTS];
   private static int bufferWidth;
   private static int bufferHeight;

   private FrameGrabber() {
   }

   /** Called on the render thread once a frame, after the whole frame (with the HUD) is drawn. */
   public static void frameDone() {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget target = org.vexclient.impl.compat.McCompat.mainRenderTarget();
      GpuTexture texture = target.getColorTexture();
      if (texture == null) {
         return;
      }
      int width = texture.getWidth(0);
      int height = texture.getHeight(0);
      if (!ReplayBuffer.wantsFrame(width, height)) {
         if (!ReplayBuffer.active()) {
            release();
         }
         return;
      }
      if (texture.getFormat().blockSize() != 4) {
         return;
      }
      if (width != bufferWidth || height != bufferHeight) {
         release();
         bufferWidth = width;
         bufferHeight = height;
      }
      int slot = -1;
      for (int i = 0; i < SLOTS; ++i) {
         if (!busy[i]) {
            slot = i;
            break;
         }
      }
      if (slot < 0) {
         return;
      }
      if (buffers[slot] == null) {
         buffers[slot] = RenderSystem.getDevice().createBuffer(() -> "VexClient replay frame", USAGE, (long)width * height * 4L);
      }
      GpuBuffer buffer = buffers[slot];
      int used = slot;
      busy[used] = true;
      long time = System.nanoTime();
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      encoder.copyTextureToBuffer(texture, buffer, 0L, () -> {
         try (com.mojang.renderpearl.api.buffers.GpuBufferSlice.MappedView view = buffer.map(true, false)) {
            ReplayBuffer.frameReady(view.data(), width, height, time);
         } finally {
            busy[used] = false;
            if (buffers[used] != buffer) {
               // The window was resized while this one was in flight; it's no longer needed.
               buffer.close();
            }
         }
      }, 0);
   }

   private static void release() {
      for (int i = 0; i < SLOTS; ++i) {
         if (buffers[i] != null && !busy[i]) {
            buffers[i].close();
         }
         buffers[i] = null;
      }
      bufferWidth = 0;
      bufferHeight = 0;
   }
}
