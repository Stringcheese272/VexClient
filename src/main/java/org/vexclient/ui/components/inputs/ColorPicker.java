package org.vexclient.ui.components.inputs;

import java.awt.Color;
import java.awt.image.BufferedImage;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.config.property.ColorProperty;
import java.util.List;
import java.util.Locale;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.ElementRenderer;
import org.vexclient.ui.RenderScope;

public class ColorPicker extends Element {
   private static final int PADDING = 10;
   private static final int SIZE = 100;
   private static final int SLIDER_HEIGHT = 10;
   private static final int GAP = 10;
   private static final int OPACITY_Y = 10;
   private static final int SQUARE_Y = 30;
   private static final int HUE_Y = 140;
   private static final int STRIP = 256;
   /** The hex code box under the hue slider. */
   private static final int HEX_Y = 160;
   private static final int HEX_HEIGHT = 24;
   private static final IdentifierRef SATURATION = IdentifierRef.ofVex("textures/gui/color_picker/saturation");
   private static final IdentifierRef BRIGHTNESS = IdentifierRef.ofVex("textures/gui/color_picker/brightness");
   private static final IdentifierRef OPACITY = IdentifierRef.ofVex("textures/gui/color_picker/opacity");
   private static final IdentifierRef HUE = IdentifierRef.ofVex("textures/gui/color_picker/hue");
   private static boolean stripsRegistered = false;
   private final ColorProperty prop;
   private float hue;
   private float saturation;
   private float brightness;
   private float opacity;
   private Part dragging = null;
   private final TextInput hex;
   /** Whether the hex box shows a code that isn't a valid color. */
   private boolean hexInvalid;

   public ColorPicker(ColorProperty prop) {
      this.prop = prop;
      this.width = 120;
      this.height = HEX_Y + HEX_HEIGHT + 10;
      this.syncFromColor();
      this.hex = new TextInput("#RRGGBB", 9, 100, this::typedHex).text(toHex(prop.value));
      this.hex.height = HEX_HEIGHT;
      this.hex.x = 10;
      this.hex.y = HEX_Y;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      registerStrips();
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.getPopupBg(), Theme.withAlpha(0.14F, Theme.FOREGROUND.value));
      this.renderOpacity(renderScope);
      this.renderSquare(renderScope);
      this.renderHue(renderScope);
      if (!this.hex.focused) {
         // Keep the box in step with the sliders while you're not typing in it.
         this.hex.text(toHex(this.prop.value));
         this.hexInvalid = false;
      }
      ElementRenderer.render(List.of(this.hex), ctx.elapsed, renderScope, ctx.mouseX, ctx.mouseY, ctx.childFrame());
      if (this.hexInvalid) {
         renderScope.drawRoundedRectangle(10, HEX_Y, 100, HEX_HEIGHT, Theme.WIDGET_RADIUS.value, 1, 0, 0xFFE05555);
      }
   }

   /** A hex code typed in the box: applied as soon as it's a whole color. */
   private void typedHex(String text) {
      Integer color = parseHex(text);
      this.hexInvalid = color == null && !text.isEmpty();
      if (color != null) {
         this.prop.value = color;
         this.syncFromColor();
      }
   }

   /** #RRGGBB (opaque) or #AARRGGBB, with or without the #. Null if it isn't one. */
   static Integer parseHex(String text) {
      String hex = text.trim();
      if (hex.startsWith("#")) {
         hex = hex.substring(1);
      }
      if (!hex.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) {
         return null;
      }
      long value = Long.parseLong(hex, 16);
      return hex.length() == 6 ? (int)(0xFF000000L | value) : (int)value;
   }

   static String toHex(int color) {
      int alpha = color >>> 24 & 255;
      return alpha == 255 ? String.format(Locale.ROOT, "#%06X", color & 16777215) : String.format(Locale.ROOT, "#%08X", color);
   }

   public void keyPressed(int keyCode, int scanCode, int modifiers) {
      // Ctrl+V with a hex code on the clipboard replaces the whole box.
      if (this.hex.focused && keyCode == 86 && (modifiers & 2) != 0) {
         String clip = net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard();
         if (clip != null && parseHex(clip) != null) {
            this.hex.text(clip.trim());
            this.typedHex(this.hex.getText());
            return;
         }
      }
      ElementRenderer.keyPressed(List.of(this.hex), keyCode, scanCode, modifiers);
   }

   private void renderOpacity(RenderScope renderScope) {
      renderScope.drawTexture(OPACITY, 10, 10, 0.0F, 0.0F, 100, 10, -16777216 | this.prop.value);
      drawMarker(renderScope, 10 + (int)(this.opacity * 100.0F), 10);
   }

   private void renderSquare(RenderScope renderScope) {
      renderScope.fill(10, 30, 110, 130, -16777216 | Color.HSBtoRGB(this.hue, 1.0F, 1.0F));
      renderScope.drawTexture(SATURATION, 10, 30, 0.0F, 0.0F, 100, 100, -1);
      renderScope.drawTexture(BRIGHTNESS, 10, 30, 0.0F, 0.0F, 100, 100, -1);
      int selX = 10 + (int)(this.saturation * 100.0F) - 4;
      int selY = 30 + (int)((1.0F - this.brightness) * 100.0F) - 4;
      renderScope.fill(selX, selY, selX + 8, selY + 8, -16777216 | this.prop.value);
      renderScope.drawBorder(selX, selY, 8, 8, -1);
   }

   private void renderHue(RenderScope renderScope) {
      renderScope.drawTexture(HUE, 10, 140, 0.0F, 0.0F, 100, 10, -1);
      drawMarker(renderScope, 10 + (int)(this.hue * 100.0F), 140);
   }

   private static void registerStrips() {
      if (!stripsRegistered) {
         BufferedImage saturation = new BufferedImage(256, 1, 2);
         BufferedImage brightness = new BufferedImage(1, 256, 2);
         BufferedImage opacity = new BufferedImage(256, 1, 2);
         BufferedImage hue = new BufferedImage(256, 1, 2);

         for(int i = 0; i < 256; ++i) {
            int alpha = i * 255 / 255;
            saturation.setRGB(i, 0, 255 - alpha << 24 | 16777215);
            brightness.setRGB(0, i, alpha << 24);
            opacity.setRGB(i, 0, alpha << 24 | 16777215);
            hue.setRGB(i, 0, -16777216 | Color.HSBtoRGB((float)i / 256.0F, 1.0F, 1.0F));
         }

         Providers.vex.registerBufferedImageTexture(SATURATION, saturation);
         Providers.vex.registerBufferedImageTexture(BRIGHTNESS, brightness);
         Providers.vex.registerBufferedImageTexture(OPACITY, opacity);
         Providers.vex.registerBufferedImageTexture(HUE, hue);
         stripsRegistered = true;
      }
   }

   private static void drawMarker(RenderScope renderScope, int x, int sliderY) {
      renderScope.fill(x - 2, sliderY - 2, x + 2, sliderY + 10 + 2, -1);
      renderScope.fill(x - 1, sliderY - 1, x + 1, sliderY + 10 + 1, -16777216);
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      boolean wasTyping = this.hex.focused;
      ElementRenderer.mouseClicked(List.of(this.hex), mouseX, mouseY, button);
      if (this.hex.focused && !wasTyping) {
         // Start at the end of the code, so Backspace clears it.
         this.hex.text(this.hex.getText());
      }
      this.dragging = this.hex.focused ? null : this.getPartAt(mouseX, mouseY);
      this.update(mouseX, mouseY);
   }

   public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      this.update(mouseX, mouseY);
   }

   public void mouseReleased(double mouseX, double mouseY, int button) {
      this.dragging = null;
   }

   private Part getPartAt(double mouseX, double mouseY) {
      if (!(mouseX < (double)6.0F) && !(mouseX > (double)114.0F)) {
         if (mouseY >= (double)6.0F && mouseY <= (double)24.0F) {
            return ColorPicker.Part.OPACITY;
         } else if (mouseY >= (double)30.0F && mouseY <= (double)130.0F) {
            return ColorPicker.Part.SQUARE;
         } else {
            return mouseY >= (double)136.0F && mouseY <= (double)154.0F ? ColorPicker.Part.HUE : null;
         }
      } else {
         return null;
      }
   }

   private void update(double mouseX, double mouseY) {
      if (this.dragging != null) {
         float x = clamp01((float)(mouseX - (double)10.0F) / 100.0F);
         switch (this.dragging.ordinal()) {
            case 0:
               this.opacity = x;
               break;
            case 1:
               this.saturation = x;
               this.brightness = 1.0F - clamp01((float)(mouseY - (double)30.0F) / 100.0F);
               break;
            case 2:
               this.hue = x;
         }

         int rgb = Color.HSBtoRGB(this.hue, this.saturation, this.brightness) & 16777215;
         this.prop.value = (int)(this.opacity * 255.0F) << 24 | rgb;
      }
   }

   private void syncFromColor() {
      int rgb = this.prop.value & 16777215;
      float[] hsb = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (float[])null);
      this.hue = hsb[0];
      this.saturation = hsb[1];
      this.brightness = hsb[2];
      int alpha = this.prop.value >>> 24 & 255;
      this.opacity = (float)(alpha == 0 ? 255 : alpha) / 255.0F;
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static enum Part {
      OPACITY,
      SQUARE,
      HUE;

      // $FF: synthetic method
      private static Part[] $values() {
         return new Part[]{OPACITY, SQUARE, HUE};
      }
   }
}
