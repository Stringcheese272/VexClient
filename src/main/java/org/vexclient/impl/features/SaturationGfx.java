package org.vexclient.impl.features;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.vexclient.mod.mods.SaturationMod;

/** Saturation's drawing calls on this version's GUI graphics. */
public record SaturationGfx(GuiGraphicsExtractor graphics) implements SaturationMod.Gfx {
   public void sprite(Identifier sprite, int x, int y, int w, int h, int argb) {
      this.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, argb);
   }

   public void blit(Identifier texture, int x, int y, int u, int v, int w, int h, int argb) {
      this.graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, (float)u, (float)v, w, h, 256, 256, argb);
   }

   public void text(String text, int x, int y, float scale, int dx, int dy, int argb) {
      this.graphics.pose().pushMatrix();
      this.graphics.pose().translate((float)x, (float)y);
      this.graphics.pose().scale(scale, scale);
      this.graphics.text(Minecraft.getInstance().font, text, dx, dy, argb, true);
      this.graphics.pose().popMatrix();
   }
}
