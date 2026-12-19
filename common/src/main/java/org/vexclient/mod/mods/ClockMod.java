package org.vexclient.mod.mods;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class ClockMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty format = Property.select(0, "24 hour", "12 hour");
   private static final BoolProperty showSeconds = Property.bool(false);
   private static final ModLayout layout = new ModLayout(60, Fonts.getHeight());

   public ClockMod() {
      super((new ModSpec("Clock", "clock")).description("Displays the current real-world time").version("v0.2.0").tags("HUD"), enabled.named("Enabled"), format.named("Format").description("24-hour or 12-hour time"), showSeconds.named("Show seconds").description("Include seconds in the time"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      this.renderClock(scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderClock(scope);
   }

   private void renderClock(RenderScope scope) {
      String text = this.buildTimeString(LocalTime.now());
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
      layout.height = 18 * text.split("\n").length;
   }

   private String buildTimeString(LocalTime time) {
      String var10000;
      switch (format.value) {
         case 1 -> var10000 = time.format(showSeconds.value ? DateTimeFormatter.ofPattern("hh:mm:ss a") : DateTimeFormatter.ofPattern("hh:mm a"));
         default -> var10000 = time.format(showSeconds.value ? DateTimeFormatter.ofPattern("HH:mm:ss") : DateTimeFormatter.ofPattern("HH:mm"));
      }

      return var10000;
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
