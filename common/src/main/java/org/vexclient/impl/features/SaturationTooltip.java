package org.vexclient.impl.features;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.vexclient.mod.mods.SaturationMod;

/** Saturation: the hunger and saturation icons in a food's tooltip. */
public record SaturationTooltip(SaturationMod.FoodLine line) implements ClientTooltipComponent {
   public int getHeight(Font font) {
      return this.line.height();
   }

   public int getWidth(Font font) {
      return this.line.width(font);
   }

   public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
      this.line.draw(x, y, new SaturationGfx(graphics));
   }
}
