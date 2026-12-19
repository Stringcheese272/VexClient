package org.vexclient.ui.components.inputs;

import java.util.function.Function;
import java.util.function.IntSupplier;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.anim.Animation;

public class CurvePreview extends Element {
   private static final int PADDING = 14;
   private static final int TITLE_HEIGHT = 20;
   private static final float TITLE_SCALE = 0.56F;
   private static final int DOT = 7;
   private static final int RUN = 1200;
   private static final int REST = 500;
   private final IntSupplier curve;

   public CurvePreview(IntSupplier curve) {
      this.curve = curve;
      this.width = 190;
      this.height = 150;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.getPopupBg(), Theme.withAlpha(0.14F, Theme.FOREGROUND.value));
      renderScope.drawText(0.56F, "PREVIEW", 14, 12, Theme.FONT.value, Theme.getMutedFg());
      Function<Double, Double> ease = Animation.getCurve(this.curve.getAsInt());
      int graphX = 14;
      int graphY = 34;
      int graphWidth = this.width - 28;
      int graphHeight = this.height - 28 - 20;
      double min = (double)0.0F;
      double max = (double)1.0F;

      for(int i = 0; i <= graphWidth; ++i) {
         double value = (Double)ease.apply((double)i / (double)graphWidth);
         min = Math.min(min, value);
         max = Math.max(max, value);
      }

      double range = max - min;
      int startY = toY((double)0.0F, min, range, graphY, graphHeight);
      int endY = toY((double)1.0F, min, range, graphY, graphHeight);
      int guide = Theme.withAlpha(0.1F, Theme.FOREGROUND.value);
      renderScope.fill(graphX, startY, graphX + graphWidth, startY + 1, guide);
      renderScope.fill(graphX, endY, graphX + graphWidth, endY + 1, guide);
      int steps = graphWidth * 3;

      for(int i = 0; i <= steps; ++i) {
         double t = (double)i / (double)steps;
         int x = graphX + (int)(t * (double)graphWidth);
         int y = toY((Double)ease.apply(t), min, range, graphY, graphHeight);
         renderScope.fill(x - 1, y - 1, x + 1, y + 1, Theme.ACCENT.value);
      }

      double t = Math.min((double)1.0F, (double)(ctx.elapsed % 1700L) / (double)1200.0F);
      int dotX = graphX + (int)(t * (double)graphWidth);
      int dotY = toY((Double)ease.apply(t), min, range, graphY, graphHeight);
      renderScope.drawRoundedRectangle(dotX - 3, dotY - 3, 7, 7, 3, 2, Theme.FOREGROUND.value, Theme.BACKGROUND.value);
   }

   private static int toY(double value, double min, double range, int graphY, int graphHeight) {
      return graphY + graphHeight - (int)((value - min) / range * (double)graphHeight);
   }
}
