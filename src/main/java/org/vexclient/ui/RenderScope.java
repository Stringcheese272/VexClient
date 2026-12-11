package org.vexclient.ui;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.asset.SpriteRef;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.common.ref.render.MatrixStackRef;
import org.vexclient.ui.resources.ShapeCache;

public interface RenderScope {
   MatrixStackRef getMatrixStack();

   void setOpacity(float var1);

   int getColor(int var1);

   void drawRectangle(int var1, int var2, int var3, int var4, int var5);

   default void drawRoundedRectangle(int x, int y, int width, int height, int radius, int color) {
      if (color == 0 || width <= 0 || height <= 0) {
         return;
      }
      radius = Math.min(radius, Math.min(width, height) / 2);
      if (radius <= 0) {
         this.drawRectangle(x, y, width, height, color);
         return;
      }
      ShapeCache.Slices slices = ShapeCache.rounded(radius, 0);
      if (slices != null) {
         this.drawSlices(slices, x, y, width, height, color, -1, false);
      } else {
         this.drawRectangle(x, y, width, height, color);
      }
   }

   /** Draws a texture region with exact UVs (0..1). */
   void drawTextureUv(IdentifierRef sprite, int x1, int y1, int x2, int y2, float u1, float u2, float v1, float v2, int color);

   /** Glass (the blurred game behind) through part of a mask texture, with exact UVs (0..1). */
   default void drawGlassUv(IdentifierRef mask, int x1, int y1, int x2, int y2, float u1, float u2, float v1, float v2, int blur) {
   }

   /**
    * Draws a nine-slice rounded shape over a box: the corners as they are, the edges and middle
    * stretched. With topOnly, only the top row of slices (the rest is left to the caller). With
    * blur >= 0 it draws glass instead of a colour.
    */
   default void drawSlices(ShapeCache.Slices slices, int x, int y, int width, int height, int color, int blur, boolean topOnly) {
      int c = Math.min(slices.corner(), Math.min(width, height) / 2);
      float a = (float)slices.corner() / (float)slices.size();
      int[] xs = {x, x + c, x + width - c, x + width};
      int[] ys = {y, y + c, y + height - c, y + height};
      float[] uv = {0.0F, a, 1.0F - a, 1.0F};
      int rows = topOnly ? 1 : 3;
      for (int j = 0; j < rows; ++j) {
         if (ys[j + 1] <= ys[j]) {
            continue;
         }
         for (int i = 0; i < 3; ++i) {
            if (xs[i + 1] <= xs[i]) {
               continue;
            }
            if (blur >= 0) {
               this.drawGlassUv(slices.id(), xs[i], ys[j], xs[i + 1], ys[j + 1], uv[i], uv[i + 1], uv[j], uv[j + 1], blur);
            } else {
               this.drawTextureUv(slices.id(), xs[i], ys[j], xs[i + 1], ys[j + 1], uv[i], uv[i + 1], uv[j], uv[j + 1], color);
            }
         }
      }
   }

   default void drawTopRoundedRectangle(int x, int y, int width, int height, int radius, int color) {
      if (color == 0 || width <= 0 || height <= 0) {
         return;
      }
      radius = Math.min(radius, Math.min(width, height) / 2);
      ShapeCache.Slices slices = radius > 0 ? ShapeCache.rounded(radius, 0) : null;
      if (slices == null) {
         this.drawRectangle(x, y, width, height, color);
         return;
      }
      // Rounded top row; the rest is square.
      this.drawSlices(slices, x, y, width, height, color, -1, true);
      int c = Math.min(slices.corner(), Math.min(width, height) / 2);
      if (height > c) {
         this.drawRectangle(x, y + c, width, height - c, color);
      }
   }

   default void drawGlass(int x, int y, int width, int height, int radius, int blur) {
      if (width <= 0 || height <= 0) {
         return;
      }
      radius = Math.min(radius, Math.min(width, height) / 2);
      ShapeCache.Slices slices = radius > 0 ? ShapeCache.rounded(radius, 0) : null;
      if (slices == null) {
         this.drawGlass(ShapeCache.square(), x, y, width, height, blur);
      } else {
         this.drawSlices(slices, x, y, width, height, -1, Math.max(0, blur), false);
      }
   }

   default void drawGlass(IdentifierRef mask, int x, int y, int width, int height, int blur) {
   }

   default void drawGlassRectangle(int x, int y, int width, int height, int radius, int blur, int thickness, int background, int border) {
      if (blur > 0 && background >>> 24 < 255) {
         this.drawGlass(x, y, width, height, radius, blur);
      }

      this.drawRoundedRectangle(x, y, width, height, radius, thickness, background, border);
   }

   default void drawRoundedBorder(int x, int y, int width, int height, int radius, int thickness, int color) {
      if (color == 0 || thickness <= 0 || width <= 0 || height <= 0) {
         return;
      }
      radius = Math.min(radius, Math.min(width, height) / 2);
      thickness = Math.min(thickness, Math.min(width, height) / 2);
      if (radius <= 0) {
         this.drawBorder(x, y, width, height, color);
         return;
      }
      ShapeCache.Slices slices = ShapeCache.rounded(radius, thickness);
      if (slices != null) {
         this.drawSlices(slices, x, y, width, height, color, -1, false);
      }
   }

   default void drawRoundedRectangle(int x, int y, int width, int height, int radius, int thickness, int background, int border) {
      this.drawRoundedRectangle(x, y, width, height, radius, background);
      this.drawRoundedBorder(x, y, width, height, radius, thickness, border);
   }

   default void drawProgressBar(int x, int y, int width, int height, int radius, int track, int fill, float progress) {
      if (width <= 0 || height <= 0) {
         return;
      }
      this.drawRoundedRectangle(x, y, width, height, radius, track);
      float clamped = Math.max(0.0F, Math.min(1.0F, progress));
      int filled = Math.round((float)width * clamped);
      if (filled <= 0 || fill == 0) {
         return;
      }
      // The fill is its own rounded bar, at least as wide as it is tall so its ends stay round.
      this.drawRoundedRectangle(x, y, Math.min(width, Math.max(filled, height)), height, radius, fill);
   }

   void drawBorder(int var1, int var2, int var3, int var4, int var5);

   void fill(int var1, int var2, int var3, int var4, int var5);

   void drawText(String var1, int var2, int var3, int var4, int var5);

   void drawText(float var1, String var2, int var3, int var4, int var5, int var6);

   void drawTexture(IdentifierRef var1, int var2, int var3, float var4, float var5, int var6, int var7);

   void drawTexture(IdentifierRef var1, int var2, int var3, float var4, float var5, int var6, int var7, int var8);

   void drawTexture(IdentifierRef var1, int var2, int var3, float var4, float var5, int var6, int var7, int var8, int var9, int var10, int var11);

   void drawTexture(IdentifierRef var1, int var2, int var3, float var4, float var5, int var6, int var7, int var8, int var9, int var10, int var11, int var12);

   void drawSpriteStretched(SpriteRef var1, int var2, int var3, int var4, int var5);

   void drawSpriteStretched(SpriteRef var1, int var2, int var3, int var4, int var5, int var6);

   void drawItem(ItemStackRef var1, int var2, int var3);

   void enableScissor(int var1, int var2, int var3, int var4);

   void disableScissor();

   boolean scissorContains(int var1, int var2);

   int getScaledWindowWidth();

   int getScaledWindowHeight();

   void draw();
}
