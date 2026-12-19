package org.vexclient.mod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.NamedProperty;
import org.vexclient.ui.RenderScope;

/**
 * A HUD that moves one of Minecraft's own HUD elements (hotbar, action bar, boss bar).
 * Minecraft still draws the element; while it draws, the drawing is moved and scaled so the
 * element's box lands on this HUD's position.
 */
public abstract class VanillaHudMod extends Mod implements HudMod {
   protected final BoolProperty enabledProp;
   protected final ModLayout layout;
   private boolean pushed;

   protected VanillaHudMod(ModSpec spec, BoolProperty enabled, ModLayout layout, NamedProperty... extra) {
      super(spec, concat(enabled.named("Enabled"), layout.prop(), extra));
      this.enabledProp = enabled;
      this.layout = layout;
      layout.renderBackground = false;
   }

   private static NamedProperty[] concat(NamedProperty first, NamedProperty layout, NamedProperty[] extra) {
      NamedProperty[] all = new NamedProperty[extra.length + 2];
      all[0] = first;
      System.arraycopy(extra, 0, all, 1, extra.length);
      all[all.length - 1] = layout;
      return all;
   }

   /** Top-left corner of the element where vanilla draws it, in GUI pixels. */
   protected abstract float vanillaX(int screenWidth);

   protected abstract float vanillaY(int screenHeight);

   /** Size of the element's box in GUI pixels (used for the HUD editor frame). */
   protected abstract int boxWidth();

   protected abstract int boxHeight();

   /** Called before Minecraft draws the element. */
   public final void begin(GuiGraphicsExtractor graphics) {
      this.pushed = this.isEnabled();
      if (this.pushed) {
         float scale = this.layout.scale.value;
         graphics.pose().pushMatrix();
         graphics.pose().translate((float)this.layout.x.value, (float)this.layout.y.value);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-this.vanillaX(graphics.guiWidth()), -this.vanillaY(graphics.guiHeight()));
      }
   }

   /** Called after Minecraft draws the element. */
   public final void end(GuiGraphicsExtractor graphics) {
      if (this.pushed) {
         graphics.pose().popMatrix();
         this.pushed = false;
      }
   }

   public void placeDefault(int screenWidth, int screenHeight) {
      // Keep the element where vanilla draws it, adjusted for the starting size.
      float scale = this.layout.scale.value;
      float x = this.vanillaX(screenWidth);
      float y = this.vanillaY(screenHeight);
      this.layout.x.value = Math.round(x + this.boxWidth() * (1.0F - scale) / 2.0F);
      this.layout.y.value = Math.round(y + this.boxHeight() * (1.0F - scale));
   }

   // Minecraft draws the element itself; the HUD only needs its box size.
   public void renderHud(RenderScope scope) {
      this.layout.width = this.boxWidth();
      this.layout.height = this.boxHeight();
   }

   public void renderDummy(RenderScope scope) {
      this.renderHud(scope);
   }

   public ModLayout getDimensions() {
      return this.layout;
   }

   public boolean isEnabled() {
      return this.enabledProp.value;
   }

   public void onEnabled(boolean e) {
      this.enabledProp.value = e;
   }

   /**
    * A sample of the element for the preview card in its settings, where Minecraft isn't drawing the
    * real one. Uses the box's own coordinates; Minecraft's font is drawn at scale 0.5 for its normal size.
    */
   public void renderPreview(RenderScope scope) {
   }

   /** Minecraft-font text centred in the box. */
   protected void centeredText(RenderScope scope, String text, float scale, int y, int color) {
      int width = (int)(org.vexclient.ui.resources.Fonts.getWidth(text, 0) * scale);
      scope.drawText(scale, text, (this.boxWidth() - width) / 2, y, 0, color);
   }
}
