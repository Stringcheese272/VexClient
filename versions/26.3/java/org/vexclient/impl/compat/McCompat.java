package org.vexclient.impl.compat;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Panorama;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.TeamColor;
import org.jetbrains.annotations.Nullable;

/** The Minecraft calls that differ between versions. This copy is for Minecraft 26.3. */
public final class McCompat {
   private McCompat() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static @Nullable Screen screen() {
      return mc().gui.screen();
   }

   public static void setScreen(@Nullable Screen screen) {
      mc().gui.setScreen(screen);
   }

   public static void setOverlay(@Nullable Overlay overlay) {
      mc().gui.setOverlay(overlay);
   }

   public static ToastManager toastManager() {
      return mc().gui.toastManager();
   }

   public static @Nullable BossHealthOverlay bossOverlay() {
      return mc().gui == null ? null : mc().gui.hud.getBossOverlay();
   }

   /** Rebuilds every loaded chunk (like F3+A). */
   public static void rebuildChunks() {
      if (mc().levelExtractor != null && mc().level != null) {
         mc().levelExtractor.allChanged();
      }
   }

   /** Asks Minecraft to re-check which debug renderers (hitboxes etc.) are on. */
   public static void refreshDebugRenderers() {
      if (mc().levelExtractor != null && mc().levelExtractor.debugRenderer != null) {
         mc().levelExtractor.debugRenderer.refreshRendererList();
      }
   }

   /** The sidebar slot for a team's colour, or null if the team has none. */
   public static @Nullable DisplaySlot teamSidebarSlot(PlayerTeam team) {
      return team.getColor().map(TeamColor::displaySlot).orElse(null);
   }

   public static Identifier mobEffectSprite(Holder<MobEffect> effect) {
      return net.minecraft.client.gui.Hud.getMobEffectSprite(effect);
   }

   /** Whether the HUD is hidden (F1). */
   public static boolean hudHidden() {
      return mc().gui.hud.isHidden();
   }

   public static net.minecraft.client.Camera camera() {
      return mc().gameRenderer.mainCamera();
   }

   public static RenderTarget mainRenderTarget() {
      return mc().gameRenderer.mainRenderTarget();
   }

   public static TextureTarget newTextureTarget(String name, int width, int height) {
      return new TextureTarget(name, width, height, com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, null);
   }

   public static RenderPipeline.Builder withSampler(RenderPipeline.Builder builder, String sampler) {
      return builder.withBindGroupLayout(com.mojang.renderpearl.api.pipeline.BindGroupLayout.builder().withUniform(sampler, com.mojang.renderpearl.api.pipeline.UniformType.COMBINED_IMAGE_SAMPLER).build());
   }

   public static void extractPanorama(Panorama panorama, GuiGraphicsExtractor graphics, int width, int height) {
      panorama.extractRenderState(graphics, width, height);
   }

   /** The Skys cube pipeline: vanilla panorama setup, our far-plane vertex shader, depth-tested, no depth writes. 26.3 uses reversed depth (far = 0, cleared to 0), so the test is >=. */
   public static com.mojang.renderpearl.api.pipeline.RenderPipeline skyPipeline(Identifier location, Identifier vertexShader) {
      return com.mojang.renderpearl.api.pipeline.RenderPipeline.builder()
         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
         .withLocation(location)
         .withVertexShader(vertexShader)
         .withFragmentShader(vertexShader)
         .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0)
         .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION)
         .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
         .withColorTargetState(com.mojang.renderpearl.api.pipeline.ColorTargetState.DEFAULT)
         .withDepthStencilState(new com.mojang.renderpearl.api.pipeline.DepthStencilState(com.mojang.renderpearl.api.pipeline.CompareOp.GREATER_THAN_OR_EQUAL, false))
         .build();
   }



   /** Clear Glass: writes an image into the block texture at (x, y) of the given mip level. */
   public static void writeToAtlas(net.minecraft.client.renderer.texture.TextureAtlas atlas, com.mojang.blaze3d.platform.NativeImage image, int level, int x, int y) {
      com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(atlas.getTexture(), image, level, 0, x, y);
   }
}
