package org.vexclient.ui.components.inputs;

import org.vexclient.config.Theme;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;

public class Toggle extends Element {
   public static final int SWITCH_WIDTH = 42;
   public static final int SWITCH_HEIGHT = 24;
   private BoolProperty prop;

   public Toggle(BoolProperty prop) {
      this.prop = prop;
      this.width = 42;
      this.height = 24;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      drawSwitch(renderScope, 0, 0, this.prop.value);
   }

   public static void drawSwitch(RenderScope renderScope, int x, int y, boolean on) {
      int inset = 3;
      int knob = 24 - inset * 2;
      renderScope.drawRoundedRectangle(x, y, 42, 24, 12, on ? Theme.ACCENT.value : Theme.withAlpha(0.16F, Theme.FOREGROUND.value));
      renderScope.drawRoundedRectangle(on ? x + 42 - inset - knob : x + inset, y + inset, knob, knob, knob / 2, on ? Theme.ACCENT_FG.value : Theme.withAlpha(0.8F, Theme.PRIMARY_FG.value));
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      this.prop.value = !this.prop.value;
   }
}
