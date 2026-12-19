package org.vexclient.mod.mods;

import java.util.Locale;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.HudText;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

public class MemoryMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showAmount = Property.bool(true);
   private static final ModLayout layout = new ModLayout(100, 18);

   public MemoryMod() {
      super((new ModSpec("Memory", "memory")).description("Shows how much memory Minecraft is using").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showAmount.named("Show amount").description("Show used and maximum memory, not just the percentage"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      Runtime runtime = Runtime.getRuntime();
      long used = runtime.totalMemory() - runtime.freeMemory();
      this.draw(scope, used, runtime.maxMemory());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 1610612736L, 4294967296L);
   }

   private void draw(RenderScope scope, long used, long max) {
      int percent = (int)(used * 100L / Math.max(1L, max));
      String text = showAmount.value
         ? String.format(Locale.ROOT, "Mem: %d%% (%d/%d MB)", percent, used / 1048576L, max / 1048576L)
         : "Mem: " + percent + "%";
      HudText.line(scope, layout, text);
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
