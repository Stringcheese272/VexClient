package org.vexclient.mod;

import java.util.List;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** Helpers for simple text HUDs: draws lines and sizes the HUD's box to fit them. */
public final class HudText {
   private static final int LINE_GAP = 2;

   private HudText() {
   }

   public static void line(RenderScope scope, ModLayout layout, String text) {
      lines(scope, layout, List.of(text));
   }

   public static void lines(RenderScope scope, ModLayout layout, List<String> lines) {
      int y = 0;
      int width = 0;
      for (String line : lines) {
         scope.drawText(line, 0, y, layout.font.value, layout.fgColor.value);
         width = Math.max(width, Fonts.getWidth(line, layout.font.value));
         y += Fonts.getHeight() + LINE_GAP;
      }
      layout.width = Math.max(width, 1);
      layout.height = Math.max(y - LINE_GAP, Fonts.getHeight());
   }
}
