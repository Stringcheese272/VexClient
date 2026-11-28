package org.vexclient.ui.components.inputs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import org.vexclient.config.Theme;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;

public class Slider extends Element {
   private static final int TRACK_HEIGHT = 6;
   private static final int KNOB = 16;
   private static final int VALUE_WIDTH = 72;
   private static final int VALUE_GAP = 14;
   private static final int MAX_DECIMALS = 3;
   private final double min;
   private final double max;
   private final double step;
   private final int decimals;
   private final String unit;
   private final DoubleSupplier value;
   private final DoubleConsumer onChange;
   private boolean dragging = false;

   private Slider(double min, double max, String step, String unit, DoubleSupplier value, DoubleConsumer onChange) {
      this.min = min;
      this.max = max;
      this.step = Double.parseDouble(step);
      this.unit = unit;
      this.value = value;
      this.onChange = onChange;
      this.decimals = Math.min(3, Math.max(0, (new BigDecimal(step)).stripTrailingZeros().scale()));
      this.width = 280;
      this.height = 32;
   }

   public static Slider of(IntProperty prop) {
      return new Slider((double)prop.min, (double)prop.max, Integer.toString(prop.step), prop.unit, () -> (double)prop.value, (v) -> prop.value = (int)Math.round(v));
   }

   public static Slider of(FloatProperty prop) {
      return new Slider((double)prop.min, (double)prop.max, Float.toString(prop.step), prop.unit, () -> (double)prop.value, (v) -> prop.value = (float)v);
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      double current = this.value.getAsDouble();
      float progress = (float)Math.max((double)0.0F, Math.min((double)1.0F, (current - this.min) / (this.max - this.min)));
      int trackWidth = this.getTrackWidth();
      int trackY = (this.height - 6) / 2;
      int fillWidth = (int)((float)trackWidth * progress);
      renderScope.drawRoundedRectangle(8, trackY, trackWidth, 6, 3, Theme.withAlpha(0.14F, Theme.FOREGROUND.value));
      if (fillWidth > 0) {
         renderScope.drawRoundedRectangle(8, trackY, fillWidth, 6, 3, Theme.ACCENT.value);
      }

      boolean knobHovered = this.dragging || ctx.isHovering(fillWidth, 0, 16, this.height);
      renderScope.drawRoundedRectangle(fillWidth, (this.height - 16) / 2, 16, 16, 8, 3, knobHovered ? Theme.ACCENT.value : Theme.FOREGROUND.value, Theme.BACKGROUND.value);
      int valueX = this.width - 72;
      renderScope.drawRoundedRectangle(valueX, 0, 72, this.height, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.07F, Theme.FOREGROUND.value));
      renderScope.getMatrixStack().push();
      renderScope.getMatrixStack().translate((float)valueX, 0.0F);
      Field.drawCenteredText(renderScope, this.format(current), 72, this.height, Theme.FONT.value, Theme.FOREGROUND.value);
      renderScope.getMatrixStack().pop();
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      this.dragging = mouseX >= (double)0.0F && mouseX <= (double)(this.getTrackWidth() + 16) && mouseY >= (double)0.0F && mouseY <= (double)this.height;
      if (this.dragging) {
         this.setFromMouse(mouseX);
      }

   }

   public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (this.dragging) {
         this.setFromMouse(mouseX);
      }

   }

   public void mouseReleased(double mouseX, double mouseY, int button) {
      this.dragging = false;
   }

   private void setFromMouse(double mouseX) {
      double progress = Math.max((double)0.0F, Math.min((double)1.0F, (mouseX - (double)8.0F) / (double)this.getTrackWidth()));
      double raw = this.min + progress * (this.max - this.min);
      double snapped = this.min + (double)Math.round((raw - this.min) / this.step) * this.step;
      double rounded = BigDecimal.valueOf(snapped).setScale(this.decimals, RoundingMode.HALF_UP).doubleValue();
      this.onChange.accept(Math.max(this.min, Math.min(this.max, rounded)));
   }

   private String format(double current) {
      String number = String.format(Locale.ROOT, "%." + this.decimals + "f", current);
      if (this.unit.isEmpty()) {
         return number;
      } else {
         return Character.isLetter(this.unit.charAt(0)) ? number + " " + this.unit : number + this.unit;
      }
   }

   private int getTrackWidth() {
      return this.width - 72 - 14 - 16;
   }
}
