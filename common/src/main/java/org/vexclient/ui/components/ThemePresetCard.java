package org.vexclient.ui.components;

import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class ThemePresetCard extends Element {
   public static final int HEIGHT = 92;
   public static final int MIN_WIDTH = 100;
   private static final int PADDING = 10;
   private static final int PREVIEW_HEIGHT = 44;
   private static final float NAME_SCALE = 0.68F;
   private final Theme.Preset preset;
   private final Runnable onApply;

   public ThemePresetCard(Theme.Preset preset, int width, Runnable onApply) {
      this.preset = preset;
      this.onApply = onApply;
      this.width = width;
      this.height = 92;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean active = this.preset.isActive();
      int border = active ? Theme.ACCENT.value : Theme.withAlpha(ctx.isHovering() ? 0.22F : 0.06F, Theme.FOREGROUND.value);
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, active ? 2 : 1, Theme.PRIMARY.value, border);
      int previewWidth = this.width - 20;
      renderScope.drawRoundedRectangle(10, 10, previewWidth, 44, 8, this.preset.background());
      renderScope.drawRoundedRectangle(18, 18, previewWidth * 6 / 10, 5, 3, Theme.withAlpha(0.8F, this.preset.foreground()));
      renderScope.drawRoundedRectangle(18, 34, 34, 12, 4, this.preset.accent());
      renderScope.drawRoundedRectangle(57, 34, 22, 12, 4, this.preset.primary());
      int nameY = 54 + (this.height - 10 - 44 - (int)((float)Fonts.getHeight() * 0.68F)) / 2;
      renderScope.drawText(0.68F, this.preset.name(), 10, nameY, Theme.FONT.value, Theme.FOREGROUND.value);
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      this.preset.apply();
      this.onApply.run();
   }
}
