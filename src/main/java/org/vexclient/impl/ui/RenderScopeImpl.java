package org.vexclient.impl.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.ColoredRectangleRenderState;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.GuiTextRenderState;
import net.minecraft.client.gui.render.state.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.ReportedException;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.asset.SpriteRef;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.common.ref.render.MatrixStackRef;
import org.vexclient.impl.ref.Matrix3x2fStackRef;
import org.vexclient.core.VexClient;
import org.vexclient.core.mixin.DrawContextAccessor;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.SvgTexture;

public class RenderScopeImpl implements RenderScope {
   public final Matrix3x2fStackRef matrices;
   public final GuiRenderState state;
   private ScissorStack scissorStack;
   private int opacity;
   private final Set<Integer> capturedBlurs;

   public RenderScopeImpl(GuiGraphics context) {
      this(context.pose(), ((DrawContextAccessor)context).getState());
   }

   public RenderScopeImpl(Matrix3x2fStack matrices, GuiRenderState state) {
      this.opacity = -16777216;
      this.capturedBlurs = new HashSet();
      this.matrices = new Matrix3x2fStackRef(matrices);
      this.state = state;
      this.scissorStack = new ScissorStack();
   }

   public MatrixStackRef getMatrixStack() {
      return this.matrices;
   }

   public void setOpacity(float alpha) {
      this.opacity = (int)(alpha * 255.0F) << 24;
   }

   public int getColor(int color) {
      int originalAlpha = color >>> 24 & 255;
      int newAlpha = this.opacity >>> 24 & 255;
      int mixedAlpha = originalAlpha * newAlpha / 255;
      return mixedAlpha << 24 | color & 16777215;
   }

   public void fill(int x1, int y1, int x2, int y2, int color) {
      this.state.submitGuiElement(new ColoredRectangleRenderState(RenderPipelines.GUI, TextureSetup.noTexture(), new Matrix3x2f(this.matrices.stack), x1, y1, x2, y2, color, color, this.scissorStack.peekLast()));
   }

   public void drawRectangle(int x, int y, int width, int height, int color) {
      if (color != 0) {
         color = this.getColor(color);
         int x1 = x;
         int x2 = x + width;
         int y1 = y;
         int y2 = y + height;
         if (x2 < x) {
            x1 = x2;
            x2 = x;
         }

         if (y2 < y) {
            y1 = y2;
            y2 = y;
         }

         this.fill(x1, y1, x2, y2, color);
      }
   }

   /** Real screen pixels per unit at the current transform (it already includes the menu scale). */
   private float pixelsPerUnit() {
      float guiToScreen = (float)VexClient.client.getWindow().getWidth() / (float)Math.max(1, VexClient.client.getWindow().getGuiScaledWidth());
      float sx = (float)Math.sqrt(this.matrices.stack.m00 * this.matrices.stack.m00 + this.matrices.stack.m01 * this.matrices.stack.m01);
      return sx * guiToScreen;
   }

   public void drawText(String text, int x, int y, int font, int color) {
      this.drawText(1.0F, text, x, y, font, color);
   }

   public void drawText(float scale, String text, int x, int y, int font, int color) {
      if (color != 0) {
         if (font == 0) {
            scale *= 2.0F;
         }

         int lineIndex = 0;

         for(String line : text.split("\n")) {
            int finalColor = this.getColor(color);
            this.matrices.push();
            this.matrices.translate((float)x, (float)(y + lineIndex * Fonts.getHeight()));
            this.matrices.scale(scale, scale);
            if (font != 0) {
               float ppu = this.pixelsPerUnit();
               org.vexclient.ui.resources.TextBaker.Baked baked = org.vexclient.ui.resources.TextBaker.get(line, font, ppu);
               if (baked != null) {
                  this.drawBakedText(baked, ppu, finalColor);
                  this.matrices.pop();
                  ++lineIndex;
                  continue;
               }
            }
            this.state.submitText(new GuiTextRenderState(VexClient.client.font, ((Component)(font == 0 ? Fonts.setFont(line, font) : Fonts.setSizedFont(line, font, this.pixelsPerUnit()))).getVisualOrderText(), new Matrix3x2f(this.matrices.stack), 0, font == 0 ? 1 : 8, finalColor, 0, false, false, this.scissorStack.peekLast()));
            this.matrices.pop();
            ++lineIndex;
         }

      }
   }

   /**
    * A label rendered at the screen's real resolution (see TextBaker), drawn 1:1 with its top-left
    * corner on a whole screen pixel. Its baseline sits where Minecraft's own text would put it: 8 units
    * down (the y the text is submitted at) plus 7 (where Minecraft puts a glyph's baseline).
    */
   private void drawBakedText(org.vexclient.ui.resources.TextBaker.Baked baked, float ppu, int color) {
      AbstractTexture texture = VexClient.client.getTextureManager().getTexture((Identifier)(Object)baked.id());
      float unit = 1.0F / ppu;
      Matrix3x2f pose = new Matrix3x2f(this.matrices.stack);
      pose.translate(-(float)baked.padLeft() * unit, 15.0F - (float)baked.baseline() * unit);
      pose.scale((float)baked.width() * unit, (float)baked.height() * unit);
      float guiToScreen = (float)VexClient.client.getWindow().getWidth() / (float)Math.max(1, VexClient.client.getWindow().getGuiScaledWidth());
      pose.m20 = (float)Math.round(pose.m20 * guiToScreen) / guiToScreen;
      pose.m21 = (float)Math.round(pose.m21 * guiToScreen) / guiToScreen;
      this.state.submitGuiElement(new BlitRenderState(RenderPipelines.GUI_TEXTURED, TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)), pose, 0, 0, 1, 1, 0.0F, 1.0F, 0.0F, 1.0F, color, this.scissorStack.peekLast()));
   }

   /** Draws a formatted Minecraft text component (keeps its colours) in the vanilla font, at the same 2x size as font 0. */
   public void drawComponent(Component text, int x, int y, int color, boolean shadow) {
      this.matrices.push();
      this.matrices.translate((float)x, (float)y);
      this.matrices.scale(2.0F, 2.0F);
      this.state.submitText(new GuiTextRenderState(VexClient.client.font, text.getVisualOrderText(), new Matrix3x2f(this.matrices.stack), 0, 1, this.getColor(color), 0, shadow, false, this.scissorStack.peekLast()));
      this.matrices.pop();
   }

   /** Width of a component as drawn by {@link #drawComponent}. */
   public static int componentWidth(Component text) {
      return VexClient.client.font.width(text) * 2;
   }

   public int getScaledWindowWidth() {
      return VexClient.client.getWindow().getGuiScaledWidth();
   }

   public int getScaledWindowHeight() {
      return VexClient.client.getWindow().getGuiScaledHeight();
   }

   public void drawTexture(IdentifierRef sprite, int x, int y, float u, float v, int width, int height) {
      this.drawTexture(sprite, x, y, u, v, width, height, -1);
   }

   public void drawTexture(IdentifierRef sprite, int x, int y, float u, float v, int width, int height, int color) {
      this.drawTexture(sprite, x, y, u, v, width, height, width, height, width, height, color);
   }

   public void drawTexture(IdentifierRef sprite, int x, int y, float u, float v, int width, int height, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
      this.drawTexture(sprite, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight, -1);
   }

   public void drawTexture(IdentifierRef sprite, int x, int y, float u, float v, int width, int height, int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color) {
      this.drawTexturedQuad((Identifier)(Object)sprite, x, x + width, y, y + height, (u + 0.0F) / (float)textureWidth, (u + (float)regionWidth) / (float)textureWidth, (v + 0.0F) / (float)textureHeight, (v + (float)regionHeight) / (float)textureHeight, color);
   }

   /**
    * VexClient's own images (icons, shapes, the coin) are smooth artwork: sample them smoothly so they
    * stay clean at any size. Minecraft's textures and pixel art (skins, capes, item atlases) stay sharp-edged.
    */
   private static GpuSampler samplerFor(Identifier sprite, AbstractTexture texture) {
      if ("vexclient".equals(sprite.getNamespace()) && !sprite.getPath().startsWith("textures/capes/")) {
         return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      }
      return texture.getSampler();
   }

   private void drawTexturedQuad(Identifier sprite, int x1, int x2, int y1, int y2, float u1, float u2, float v1, float v2, int color) {
      if (color != 0) {
         color = this.getColor(color);
         if (sprite.getPath().endsWith(".svg")) {
            sprite = (Identifier)(Object)SvgTexture.getSharpSvg((IdentifierRef)(Object)sprite, x2 - x1, y2 - y1);
            if (sprite == null) {
               return; // the SVG is missing or broken: draw nothing rather than crash
            }
         }

         GpuTextureView gpuTextureView = VexClient.client.getTextureManager().getTexture(sprite).getTextureView();
         AbstractTexture abstractTexture = VexClient.client.getTextureManager().getTexture(sprite);
         this.state.submitGuiElement(new BlitRenderState(RenderPipelines.GUI_TEXTURED, TextureSetup.singleTexture(gpuTextureView, samplerFor(sprite, abstractTexture)), new Matrix3x2f(this.matrices.stack), x1, y1, x2, y2, u1, u2, v1, v2, color, this.scissorStack.peekLast()));
      }
   }

   public void drawTextureUv(IdentifierRef sprite, int x1, int y1, int x2, int y2, float u1, float u2, float v1, float v2, int color) {
      this.drawTexturedQuad((Identifier)(Object)sprite, x1, x2, y1, y2, u1, u2, v1, v2, color);
   }

   public void drawGlassUv(IdentifierRef mask, int x1, int y1, int x2, int y2, float u1, float u2, float v1, float v2, int blur) {
      int color = this.getColor(-1);
      if (mask != null && color >>> 24 != 0) {
         if (this.capturedBlurs.add(blur)) {
            GlassRenderer.captureBackdrop(blur);
         }

         AbstractTexture maskTexture = VexClient.client.getTextureManager().getTexture((Identifier)(Object)mask);
         this.state.submitGuiElement(new BlitRenderState(GlassRenderer.PIPELINE, GlassRenderer.textures(maskTexture, blur), new Matrix3x2f(this.matrices.stack), x1, y1, x2, y2, u1, u2, v1, v2, color, this.scissorStack.peekLast()));
      }
   }

   public void drawGlass(IdentifierRef mask, int x, int y, int width, int height, int blur) {
      int color = this.getColor(-1);
      if (mask != null && color >>> 24 != 0) {
         if (this.capturedBlurs.add(blur)) {
            GlassRenderer.captureBackdrop(blur);
         }

         AbstractTexture maskTexture = VexClient.client.getTextureManager().getTexture((Identifier)(Object)mask);
         this.state.submitGuiElement(new BlitRenderState(GlassRenderer.PIPELINE, GlassRenderer.textures(maskTexture, blur), new Matrix3x2f(this.matrices.stack), x, y, x + width, y + height, 0.0F, 1.0F, 0.0F, 1.0F, color, this.scissorStack.peekLast()));
      }
   }

   public void enableScissor(int x1, int y1, int x2, int y2) {
      ScreenRectangle rect = (new ScreenRectangle(x1, y1, Math.max(0, x2 - x1), Math.max(0, y2 - y1))).transformAxisAligned(this.matrices.stack);
      this.scissorStack.push(rect, this.getScaledWindowWidth(), this.getScaledWindowHeight());
   }

   public void disableScissor() {
      this.scissorStack.pop();
   }

   public boolean scissorContains(int x, int y) {
      return this.scissorStack.contains(x, y);
   }

   public void drawItem(ItemStackRef stack, int x, int y) {
      this.drawItem((LivingEntity)null, VexClient.client.level, stack, x, y, 0);
   }

   private void drawItem(@Nullable LivingEntity entity, @Nullable Level world, ItemStackRef stack, int x, int y, int seed) {
      this.drawItem(entity, world, (ItemStack)(Object)stack, x, y, seed, 0);
   }

   private void drawItem(@Nullable LivingEntity entity, @Nullable Level world, ItemStack stack, int x, int y, int seed, int z) {
      if (!stack.isEmpty()) {
         TrackingItemStackRenderState keyedItemRenderState = new TrackingItemStackRenderState();
         VexClient.client.getItemModelResolver().updateForTopItem(keyedItemRenderState, stack, ItemDisplayContext.GUI, world, entity, seed);

         try {
            this.state.submitItem(new GuiItemRenderState(stack.getItem().getName().toString(), new Matrix3x2f(this.matrices.stack), keyedItemRenderState, x, y, this.scissorStack.peekLast()));
         } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.forThrowable(throwable, "Rendering item");
            CrashReportCategory crashReportSection = crashReport.addCategory("Item being rendered");
            crashReportSection.setDetail("Item Type", () -> String.valueOf(stack.getItem()));
            crashReportSection.setDetail("Item Components", () -> String.valueOf(stack.getComponents()));
            crashReportSection.setDetail("Item Foil", () -> String.valueOf(stack.hasFoil()));
            throw new ReportedException(crashReport);
         }
      }

   }

   public void drawSpriteStretched(SpriteRef sprite, int x, int y, int width, int height) {
      this.drawSpriteStretched(sprite, x, y, width, height, -1);
   }

   public void drawSpriteStretched(SpriteRef sprite, int x, int y, int width, int height, int color) {
      TextureAtlasSprite mcSprite = (TextureAtlasSprite)sprite;
      if (color != 0 && width != 0 && height != 0) {
         this.drawTexturedQuad(mcSprite.atlasLocation(), x, x + width, y, y + height, mcSprite.getU0(), mcSprite.getU1(), mcSprite.getV0(), mcSprite.getV1(), color);
      }
   }

   public void draw() {
   }

   public void drawBorder(int x, int y, int width, int height, int color) {
      this.fill(x, y, x + width, y + 1, color);
      this.fill(x, y + height - 1, x + width, y + height, color);
      this.fill(x, y + 1, x + 1, y + height - 1, color);
      this.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
   }

   public void addEntity(EntityRenderState entityState, float scale, Vector3f translation, Quaternionf rotation, @Nullable Quaternionf overrideCameraAngle, int x1, int y1, int x2, int y2) {
      Matrix3x2f mat = this.matrices.stack;
      float offsetX = mat.m20;
      float offsetY = mat.m21;
      float scaleX = mat.m00;
      float scaleY = mat.m11;
      int adjustedX1 = (int)((float)x1 * scaleX + offsetX);
      int adjustedY1 = (int)((float)y1 * scaleY + offsetY);
      int adjustedX2 = (int)((float)x2 * scaleX + offsetX);
      int adjustedY2 = (int)((float)y2 * scaleY + offsetY);
      float adjustedScale = scale * scaleX;
      this.state.submitPicturesInPictureState(new GuiEntityRenderState(entityState, translation, rotation, overrideCameraAngle, adjustedX1, adjustedY1, adjustedX2, adjustedY2, adjustedScale, this.scissorStack.peekLast()));
   }

   public static class ScissorStack {
      private final Deque<ScreenRectangle> stack = new ArrayDeque();

      /**
       * Stands in for a clip area with nothing of it on screen. The game's renderer refuses empty clip
       * areas (26.3 crashes with "Scissor size must be >0"), so a single corner pixel is used instead.
       */
      private static final ScreenRectangle NOTHING = new ScreenRectangle(0, 0, 1, 1);

      /** Clips to rect, within the clip area already in force and the screen. */
      public ScreenRectangle push(ScreenRectangle rect, int screenWidth, int screenHeight) {
         ScreenRectangle last = (ScreenRectangle)this.stack.peekLast();
         ScreenRectangle bounds = last != null ? last : new ScreenRectangle(0, 0, Math.max(1, screenWidth), Math.max(1, screenHeight));
         ScreenRectangle visible = last == NOTHING ? null : rect.intersection(bounds);
         if (visible == null || visible.width() <= 0 || visible.height() <= 0) {
            visible = NOTHING;
         }
         this.stack.addLast(visible);
         return visible;
      }

      public @Nullable ScreenRectangle pop() {
         if (this.stack.isEmpty()) {
            throw new IllegalStateException("Scissor stack underflow");
         } else {
            this.stack.removeLast();
            return (ScreenRectangle)this.stack.peekLast();
         }
      }

      public @Nullable ScreenRectangle peekLast() {
         return (ScreenRectangle)this.stack.peekLast();
      }

      public boolean contains(int x, int y) {
         return this.stack.isEmpty() || ((ScreenRectangle)this.stack.peekLast()).containsPoint(x, y);
      }
   }
}
