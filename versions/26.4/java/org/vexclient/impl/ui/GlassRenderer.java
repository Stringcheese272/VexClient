package org.vexclient.impl.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChainConfig;
import org.vexclient.config.Config;
import org.vexclient.core.VexClient;

/** Vex's frosted glass. This copy is for Minecraft 26.4, where GUI drawing takes a GuiPipeline. */
public final class GlassRenderer {
   public static final RenderPipeline PIPELINE;
   public static final GuiPipeline GUI_PIPELINE;
   private static final Identifier BLUR;
   private static final Projection PROJECTION;
   private static final ProjectionMatrixBuffer PROJECTION_BUFFER;
   private static final com.mojang.blaze3d.resource.CrossFrameResourcePool POOL;
   private static final Map<Integer, PostChain> BLURS;
   private static final Map<Integer, com.mojang.blaze3d.pipeline.TextureTarget> BACKDROPS;

   private GlassRenderer() {
   }

   private static com.mojang.blaze3d.pipeline.RenderTarget mainTarget() {
      return org.vexclient.impl.compat.McCompat.mainRenderTarget();
   }

   public static void captureBackdrop(int blur) {
      com.mojang.blaze3d.pipeline.RenderTarget main = mainTarget();
      int width = main.width;
      int height = main.height;
      com.mojang.blaze3d.pipeline.TextureTarget backdrop = (com.mojang.blaze3d.pipeline.TextureTarget)BACKDROPS.get(blur);
      if (backdrop == null) {
         backdrop = org.vexclient.impl.compat.McCompat.newTextureTarget("Vex glass " + blur, width, height);
         BACKDROPS.put(blur, backdrop);
      } else if (backdrop.width != width || backdrop.height != height) {
         backdrop.resize(width, height);
      }

      RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), backdrop.getColorTexture(), 0, 0, 0, 0, 0, width, height);
      PostChain processor = getBlur(blur);
      if (processor != null) {
         processor.process(backdrop, POOL);
      }

      POOL.endFrame();
      release(blur);
   }

   public static TextureSetup textures(TextureHandle mask, int blur) {
      GpuTextureView backdrop = ((com.mojang.blaze3d.pipeline.TextureTarget)BACKDROPS.get(blur)).getColorTextureView();
      return TextureSetup.doubleTexture(mask.textureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR), backdrop, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
   }

   private static void release(int kept) {
      BACKDROPS.entrySet().removeIf((entry) -> {
         boolean unused = (Integer)entry.getKey() != kept && !isSet((Integer)entry.getKey());
         if (unused) {
            ((com.mojang.blaze3d.pipeline.TextureTarget)entry.getValue()).destroyBuffers();
         }

         return unused;
      });
      BLURS.entrySet().removeIf((entry) -> {
         boolean unused = (Integer)entry.getKey() != kept && !isSet((Integer)entry.getKey());
         if (unused && entry.getValue() != null) {
            ((PostChain)entry.getValue()).close();
         }

         return unused;
      });
   }

   private static boolean isSet(int blur) {
      return blur == Config.menuBlur.value || blur == Config.widgetBlur.value;
   }

   private static PostChain getBlur(int blur) {
      if (!BLURS.containsKey(blur)) {
         BLURS.put(blur, loadBlur(blur));
      }

      return (PostChain)BLURS.get(blur);
   }

   private static PostChain loadBlur(int blur) {
      try {
         Reader reader = VexClient.client.getResourceManager().getResourceOrThrow(BLUR).openAsReader();

         PostChain var4;
         try {
            JsonElement json = JsonParser.parseReader(reader);
            setRadius(json, blur);
            PostChainConfig pipeline = (PostChainConfig)PostChainConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
            var4 = PostChain.load(pipeline, VexClient.client.getTextureManager(), LevelTargetBundle.MAIN_TARGETS, Identifier.fromNamespaceAndPath("vexclient", "glass_blur_" + blur), PROJECTION, PROJECTION_BUFFER);
         } catch (Throwable var6) {
            if (reader != null) {
               try {
                  reader.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (reader != null) {
            reader.close();
         }

         return var4;
      } catch (Exception e) {
         VexClient.LOGGER.error("Couldn't load the glass blur", e);
         return null;
      }
   }

   private static void setRadius(JsonElement json, int radius) {
      if (json.isJsonArray()) {
         json.getAsJsonArray().forEach((element) -> setRadius(element, radius));
      } else if (json.isJsonObject()) {
         JsonObject object = json.getAsJsonObject();
         if (object.has("name") && object.get("name").getAsString().equals("Radius")) {
            object.addProperty("value", (float)radius);
         }

         object.entrySet().forEach((entry) -> setRadius((JsonElement)entry.getValue(), radius));
      }

   }

   static {
      // The same setup as vanilla's textured GUI pipeline (RenderPipelines.gui), with our fragment shader and the blurred backdrop as Sampler1.
      PIPELINE = org.vexclient.impl.compat.McCompat.withSampler(RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
         .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(com.mojang.renderpearl.api.pipeline.BlendFunction.TRANSLUCENT))
         .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
         .withVertexShader("core/position_tex_color")
         .withFragmentShader(Identifier.fromNamespaceAndPath("vexclient", "core/glass"))
         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0)
         .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR)
         .withLocation(Identifier.fromNamespaceAndPath("vexclient", "pipeline/glass")), "Sampler1").build();
      GUI_PIPELINE = GuiPipeline.of(() -> PIPELINE);
      BLUR = Identifier.withDefaultNamespace("post_effect/blur.json");
      PROJECTION = new Projection();
      PROJECTION.setupOrtho(0.1F, 1000.0F, 1.0F, 1.0F, false);
      PROJECTION_BUFFER = new ProjectionMatrixBuffer("vex glass");
      POOL = new com.mojang.blaze3d.resource.CrossFrameResourcePool(3);
      BLURS = new HashMap();
      BACKDROPS = new HashMap();
   }
}
