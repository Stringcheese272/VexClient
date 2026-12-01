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
      IdentifierRef mask = ShapeCache.roundedRect(width, height, radius, 0);
      if (mask != null) {
         this.drawTexture(mask, x, y, 0.0F, 0.0F, width, height, color);
      } else {
         this.drawRectangle(x, y, width, height, color);
      }
   }

   default IdentifierRef getRoundedRectangle(int width, int height, int radius) {
      IdentifierRef mask = ShapeCache.roundedRect(width, height, radius, 0);
      return mask != null ? mask : ShapeCache.square();
   }

   default void drawTopRoundedRectangle(int x, int y, int width, int height, int radius, int color) {
      if (color == 0 || width <= 0 || height <= 0) {
         return;
      }
      radius = Math.min(radius, Math.min(width, height) / 2);
      IdentifierRef mask = ShapeCache.topRoundedRect(width, height, radius);
      if (mask != null) {
         this.drawTexture(mask, x, y, 0.0F, 0.0F, width, height, color);
      } else {
         this.drawRectangle(x, y, width, height, color);
      }
   }

   default void drawGlass(int x, int y, int width, int height, int radius, int blur) {
      this.drawGlass(this.getRoundedRectangle(width, height, radius), x, y, width, height, blur);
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
      IdentifierRef mask = ShapeCache.roundedRect(width, height, radius, thickness);
      if (mask != null) {
         this.drawTexture(mask, x, y, 0.0F, 0.0F, width, height, color);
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
