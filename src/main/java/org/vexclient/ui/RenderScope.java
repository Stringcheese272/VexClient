package org.vexclient.ui;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.asset.SpriteRef;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.common.ref.render.MatrixStackRef;
import org.vexclient.ui.resources.SvgTexture;

public interface RenderScope {
   MatrixStackRef getMatrixStack();

   void setOpacity(float var1);

   int getColor(int var1);

   void drawRectangle(int var1, int var2, int var3, int var4, int var5);

   default void drawRoundedRectangle(int x, int y, int width, int height, int radius, int color) {
      if (color != 0) {
         this.drawTexture(this.getRoundedRectangle(width, height, radius), x, y, 0.0F, 0.0F, width, height, color);
      }
   }

   default IdentifierRef getRoundedRectangle(int width, int height, int radius) {
      radius = Math.min(radius, width / 2);
      radius = Math.min(radius, height / 2);
      String rect = String.format("<rect width='%d' height='%d' rx='%d' ry='%d' fill='white'/>", width, height, radius, radius);
      return this.getSvgShape(rect, "rounded_" + width + "_" + height + "_" + radius, width, height);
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
      if (color != 0 && thickness > 0) {
         radius = Math.min(radius, width / 2);
         radius = Math.min(radius, height / 2);
         thickness = Math.min(thickness, Math.min(width, height) / 2);
         float inset = (float)thickness / 2.0F;
         float innerRadius = Math.max(0.0F, (float)radius - inset);
         String rect = String.format(Locale.ROOT, "<rect x='%.1f' y='%.1f' width='%.1f' height='%.1f' rx='%.1f' ry='%.1f' fill='none' stroke='white' stroke-width='%d'/>", inset, inset, (float)width - (float)thickness, (float)height - (float)thickness, innerRadius, innerRadius, thickness);
         this.drawSvgShape(rect, "rounded_border_" + width + "_" + height + "_" + radius + "_" + thickness, x, y, width, height, color);
      }
   }

   default void drawRoundedRectangle(int x, int y, int width, int height, int radius, int thickness, int background, int border) {
      this.drawRoundedRectangle(x, y, width, height, radius, background);
      this.drawRoundedBorder(x, y, width, height, radius, thickness, border);
   }

   private void drawSvgShape(String shape, String cacheKey, int x, int y, int width, int height, int color) {
      this.drawTexture(this.getSvgShape(shape, cacheKey, width, height), x, y, 0.0F, 0.0F, width, height, color);
   }

   private IdentifierRef getSvgShape(String shape, String cacheKey, int width, int height) {
      String svg = String.format("<svg xmlns='http://www.w3.org/2000/svg' width='%d' height='%d'>%s</svg>", width, height, shape);
      InputStream svgStream = new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8));
      return SvgTexture.getSvg(svgStream, IdentifierRef.ofVex("textures/gui/tmp_rect/" + cacheKey), width * 4, height * 4);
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
