package org.vexclient.ui.elements;

import java.util.function.BooleanSupplier;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.components.inputs.Toggle;
import org.vexclient.ui.resources.Fonts;

public class SwitchButton extends Element {
   private static final int HEIGHT = 34;
   private static final int PADDING_LEFT = 14;
   private static final int PADDING_RIGHT = 5;
   private static final int GAP = 10;
   private static final float TEXT_SCALE = 0.66F;
   private final String onText;
   private final String offText;
   private final BooleanSupplier value;
   private final Runnable onToggle;

   public SwitchButton(String onText, String offText, BooleanSupplier value, Runnable onToggle) {
      this.onText = onText;
      this.offText = offText;
      this.value = value;
      this.onToggle = onToggle;
      this.height = 34;
      int textWidth = Math.max(Fonts.getWidth(onText, Theme.FONT.value), Fonts.getWidth(offText, Theme.FONT.value));
      this.width = 14 + (int)((float)textWidth * 0.66F) + 10 + 42 + 5;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean on = this.value.getAsBoolean();
      float tint = ctx.isHovering() ? 0.1F : 0.06F;
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, on ? Theme.withAlpha(tint * 2.5F, Theme.ACCENT.value) : Theme.withAlpha(tint, Theme.FOREGROUND.value));
      renderScope.drawText(0.66F, on ? this.onText : this.offText, 14, Field.textY(this.height, 0.66F), Theme.FONT.value, on ? Theme.ACCENT.value : Theme.PRIMARY_FG.value);
      Toggle.drawSwitch(renderScope, this.width - 5 - 42, (this.height - 24) / 2, on);
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      this.onToggle.run();
   }
}
