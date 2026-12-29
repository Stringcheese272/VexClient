package org.vexclient.impl.features.sky;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.texture.CubemapTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.vexclient.impl.compat.McCompat;
import org.vexclient.mod.mods.SkysMod;

/**
 * Draws the Skys mod's skybox as a cube turned with the camera and at the player's field of view, in
 * place of the sky disc. This copy is for Minecraft 26.4, which draws the sky inside a render pass it
 * opens (and clears) itself, so the cube is drawn into that pass.
 */
public final class SkyBox {
   private static final Set<Identifier> LOADED = new HashSet<>();
   private static GpuBuffer vertices;
   private static Projection projection;
   private static ProjectionMatrixBuffer projectionUbo;
   private static com.mojang.blaze3d.pipeline.RenderPipeline pipeline;

   private SkyBox() {
   }

   /** Only the panorama cube draws with the player's field of view on versions that use it; not here. */
   public static boolean drawing() {
      return false;
   }

   /**
    * Puts the animation data in the cube's model-view translation, which the sky shader reads
    * instead of moving the cube (the cube only turns).
    */
   public static void encode(Matrix4f m) {
      m.m30(SkysMod.animationTime());
      m.m31((float)SkysMod.animation());
      m.m32(SkysMod.animationStrength());
   }

   public static float fov() {
      return Minecraft.getInstance().options.fov().get().floatValue();
   }

   /** Draws the sky into the pass vanilla is drawing its sky in, in place of the sky disc. */
   public static void renderIn(RenderPass pass) {
      Minecraft mc = Minecraft.getInstance();
      Identifier location = Identifier.fromNamespaceAndPath("vexclient", "textures/sky/" + SkysMod.skyId() + "/panorama");
      if (LOADED.add(location)) {
         // Load the six faces now: registering only would load them at the next resource reload.
         mc.getTextureManager().registerProvider(location, new CubemapTextureProvider());
      }
      TextureHandle texture = mc.getTextureManager().getTexture(location);
      if (vertices == null) {
         vertices = cube();
         projection = new Projection();
         projectionUbo = new ProjectionMatrixBuffer("vexclient sky");
      }
      WindowRenderState window = mc.gameRenderer.gameRenderState().windowRenderState;
      projection.setupPerspective(0.05F, 10.0F, fov(), window.width, window.height);
      GpuBufferSlice proj = projectionUbo.getBuffer(projection);

      Camera camera = McCompat.camera();
      // The cube turns the opposite way to the world for the same yaw, so flip it to keep the sky still.
      Matrix4f view = new Matrix4f().rotationX((float)Math.PI).rotateX(camera.xRot() * ((float)Math.PI / 180.0F)).rotateY(-camera.yRot() * ((float)Math.PI / 180.0F));
      encode(view);
      GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(view);

      RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
      pass.pushDebugGroup(() -> "VexClient sky");
      pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline(), pass.activeSubpass()));
      pass.setUniform("Projection", proj);
      pass.setUniform("DynamicTransforms", transforms);
      pass.setUniform("Sampler0", texture.textureView(), texture.sampler());
      pass.setVertexBuffer(0, vertices.slice());
      pass.setIndexBuffer(indices.getBuffer(36), indices.type());
      pass.drawIndexed(36, 1, 0, 0, 0);
      // Put back the projection the rest of the sky draws with.
      GpuBufferSlice vanilla = RenderSystem.getProjectionMatrixBuffer();
      if (vanilla != null) {
         pass.setUniform("Projection", vanilla);
      }
      pass.popDebugGroup();
   }

   private static GpuBuffer cube() {
      float[][] faces = {
         {-1, -1, 1, -1, 1, 1, 1, 1, 1, 1, -1, 1},
         {1, -1, 1, 1, 1, 1, 1, 1, -1, 1, -1, -1},
         {1, -1, -1, 1, 1, -1, -1, 1, -1, -1, -1, -1},
         {-1, -1, -1, -1, 1, -1, -1, 1, 1, -1, -1, 1},
         {-1, -1, -1, -1, -1, 1, 1, -1, 1, 1, -1, -1},
         {-1, 1, 1, -1, 1, -1, 1, 1, -1, 1, 1, 1}
      };
      try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(DefaultVertexFormat.POSITION.getVertexSize() * 4 * 6)) {
         BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
         for (float[] f : faces) {
            for (int i = 0; i < 12; i += 3) {
               builder.addVertex(f[i], f[i + 1], f[i + 2]);
            }
         }
         try (MeshData mesh = builder.buildOrThrow()) {
            return RenderSystem.getDevice().createBuffer(() -> "VexClient sky cube", 32, mesh.vertexBuffer());
         }
      }
   }

   /**
    * The pipeline the cube draws with: its vertex shader puts every point on the far plane, and it
    * only draws where the depth there is still clear and never writes depth, so the sky stays behind
    * the world even when drawn in the main pass.
    */
   public static com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      if (pipeline == null) {
         pipeline = McCompat.skyPipeline(Identifier.fromNamespaceAndPath("vexclient", "pipeline/sky"), Identifier.fromNamespaceAndPath("vexclient", "core/sky"));
      }
      return pipeline;
   }
}
