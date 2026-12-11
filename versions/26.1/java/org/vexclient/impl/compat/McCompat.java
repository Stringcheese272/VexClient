package org.vexclient.impl.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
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
import org.jetbrains.annotations.Nullable;

/** The Minecraft calls that differ between versions. This copy is for Minecraft 26.1, 26.1.1 and 26.1.2. */
public final class McCompat {
   private McCompat() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   public static @Nullable Screen screen() {
      return mc().screen;
   }

   public static void setScreen(@Nullable Screen screen) {
      mc().setScreen(screen);
   }

   public static void setOverlay(@Nullable Overlay overlay) {
      mc().setOverlay(overlay);
   }

   public static ToastManager toastManager() {
      return mc().getToastManager();
   }

   public static @Nullable BossHealthOverlay bossOverlay() {
      return mc().gui == null ? null : mc().gui.getBossOverlay();
   }

   /** Rebuilds every loaded chunk (like F3+A). */
   public static void rebuildChunks() {
      if (mc().levelRenderer != null && mc().level != null) {
         mc().levelRenderer.allChanged();
      }
   }

   /** Asks Minecraft to re-check which debug renderers (hitboxes etc.) are on. */
   public static void refreshDebugRenderers() {
      if (mc().levelRenderer != null && mc().levelRenderer.debugRenderer != null) {
         mc().levelRenderer.debugRenderer.refreshRendererList();
      }
   }

   /** The sidebar slot for a team's colour, or null if the team has none. */
   public static @Nullable DisplaySlot teamSidebarSlot(PlayerTeam team) {
      return DisplaySlot.teamColorToSlot(team.getColor());
   }

   public static Identifier mobEffectSprite(Holder<MobEffect> effect) {
      return net.minecraft.client.gui.Gui.getMobEffectSprite(effect);
   }

   /** Whether the HUD is hidden (F1). */
   public static boolean hudHidden() {
      return mc().options.hideGui;
   }

   public static net.minecraft.client.Camera camera() {
      return mc().gameRenderer.getMainCamera();
   }

   public static RenderTarget mainRenderTarget() {
      return mc().getMainRenderTarget();
   }

   public static TextureTarget newTextureTarget(String name, int width, int height) {
      return new TextureTarget(name, width, height, false);
   }

   public static RenderPipeline.Builder withSampler(RenderPipeline.Builder builder, String sampler) {
      return builder.withSampler(sampler);
   }

   public static void extractPanorama(Panorama panorama, GuiGraphicsExtractor graphics, int width, int height) {
      panorama.extractRenderState(graphics, width, height, true);
   }

   /** The Skys cube pipeline: vanilla panorama setup, our far-plane vertex shader, depth-tested, no depth writes. */
   public static RenderPipeline skyPipeline(Identifier location, Identifier vertexShader) {
      return RenderPipeline.builder(new RenderPipeline.Snippet[]{net.minecraft.client.renderer.RenderPipelines.MATRICES_PROJECTION_SNIPPET})
         .withLocation(location)
         .withVertexShader(vertexShader)
         .withFragmentShader(vertexShader)
         .withSampler("Sampler0")
         .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS)
         .withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.LESS_THAN_OR_EQUAL, false))
         .build();
   }



   /** Clear Glass: writes an image into the block texture at (x, y) of the given mip level. */
   public static void writeToAtlas(net.minecraft.client.renderer.texture.TextureAtlas atlas, com.mojang.blaze3d.platform.NativeImage image, int level, int x, int y) {
      com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(atlas.getTexture(), image, level, 0, x, y, image.getWidth(), image.getHeight(), 0, 0);
   }
}
