package org.vexclient.impl.clips;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.vexclient.clips.ReplayBuffer;

/**
 * Copies each finished frame off the graphics card for the instant replay without waiting: a few
 * buffers take turns, and each one is read when the card says it's ready. When the clip is smaller
 * than the window, the card first scales the frame down (as Minecraft's own Tracy frame capture
 * does), so only the pixels that end up in the clip are copied, which keeps the game fast.
 */
public final class FrameGrabber {
   private static final int SLOTS = 3;
   /** MAP_READ | COPY_DST, as Minecraft's screenshot buffer uses. */
   private static final int USAGE = 9;
   /** COPY_SRC | RENDER_ATTACHMENT, for the scaled-down frame. */
   private static final int TEXTURE_USAGE = 10;
   private static final GpuBuffer[] buffers = new GpuBuffer[SLOTS];
   private static final boolean[] busy = new boolean[SLOTS];
   private static int bufferWidth;
   private static int bufferHeight;
   private static GpuTexture scaled;
   private static GpuTextureView scaledView;

   private FrameGrabber() {
   }

   /** Called on the render thread once a frame, after the whole frame (with the HUD) is drawn. */
   public static void frameDone() {
      if (!net.minecraft.client.Minecraft.getInstance().isGameLoadFinished()) {
         // Still loading: the shaders used to scale the frame may not exist yet.
         return;
      }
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
      ReplayBuffer.Session session = ReplayBuffer.session();
      if (session == null) {
         return;
      }
      int outWidth = session.outWidth;
      int outHeight = session.outHeight;
      boolean scale = outWidth != width || outHeight != height;
      if (!scale && texture.getFormat().blockSize() != 4) {
         return;
      }
      if (outWidth != bufferWidth || outHeight != bufferHeight) {
         release();
         bufferWidth = outWidth;
         bufferHeight = outHeight;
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
      GpuDevice device = RenderSystem.getDevice();
      if (buffers[slot] == null) {
         buffers[slot] = device.createBuffer(() -> "VexClient replay frame", USAGE, (long)outWidth * outHeight * 4L);
      }
      GpuTexture source = texture;
      if (scale) {
         if (scaled == null) {
            scaled = device.createTexture("VexClient replay frame", TEXTURE_USAGE, GpuFormat.RGBA8_UNORM, outWidth, outHeight, 1, 1);
            scaledView = device.createTextureView(scaled);
         }
         try (RenderPass pass = device.createCommandEncoder().createRenderPass(() -> "VexClient replay scale", net.minecraft.client.renderer.RenderPassLayouts.COLOR_ONLY, scaledView)) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.TRACY_BLIT, pass.activeSubpass()));
            pass.setUniform("InSampler", target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
         }
         source = scaled;
      }
      GpuBuffer buffer = buffers[slot];
      int used = slot;
      busy[used] = true;
      long time = System.nanoTime();
      CommandEncoder encoder = device.createCommandEncoder();
      encoder.copyTextureToBuffer(source, buffer, 0L, 0);
      // 26.4: the copy is read back once the GPU has finished it.
      RenderSystem.queueFencedTask(() -> {
         try (GpuBufferSlice.MappedView view = buffer.map(true, false)) {
            ReplayBuffer.frameReady(view.data(), outWidth, outHeight, time);
         } finally {
            busy[used] = false;
            if (buffers[used] != buffer) {
               // The clip size changed while this one was in flight; it's no longer needed.
               buffer.close();
            }
         }
      });
   }

   private static void release() {
      for (int i = 0; i < SLOTS; ++i) {
         if (buffers[i] != null && !busy[i]) {
            buffers[i].close();
         }
         buffers[i] = null;
      }
      if (scaledView != null) {
         scaledView.close();
         scaledView = null;
      }
      if (scaled != null) {
         scaled.close();
         scaled = null;
      }
      bufferWidth = 0;
      bufferHeight = 0;
   }
}
