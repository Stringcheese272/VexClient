package org.vexclient.mod.mods;

import java.util.Arrays;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class TpsMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(60, Fonts.getHeight());
   private static final int SAMPLE_COUNT = 2;
   private static final double[] samples = new double[2];
   private static long lastWorldAge;
   private static long lastRealTime;
   private static double currentTps;
   private static int sampleIndex;
   private static int samplesFilled;

   public TpsMod() {
      super((new ModSpec("TPS Display", "tps")).description("Displays the server's ticks per second").version("v0.2.0").tags("HUD"), enabled.named("Enabled"), layout.prop());
   }

   public static void onTimePacket(long worldAge) {
      long now = System.currentTimeMillis();
      if (lastWorldAge != -1L && lastRealTime != -1L) {
         long tickDelta = worldAge - lastWorldAge;
         long timeDelta = now - lastRealTime;
         if (timeDelta > 0L && tickDelta > 0L) {
            double sample = Math.min((double)tickDelta / (double)timeDelta * (double)1000.0F, (double)20.0F);
            samples[sampleIndex % 2] = sample;
            ++sampleIndex;
            samplesFilled = Math.min(samplesFilled + 1, 2);
            double sum = (double)0.0F;

            for(int i = 0; i < samplesFilled; ++i) {
               sum += samples[i];
            }

            currentTps = sum / (double)samplesFilled;
         }
      }

      lastWorldAge = worldAge;
      lastRealTime = now;
   }

   public static void reset() {
      lastWorldAge = -1L;
      lastRealTime = -1L;
      currentTps = (double)20.0F;
      sampleIndex = 0;
      samplesFilled = 2;
      Arrays.fill(samples, (double)20.0F);
   }

   public void renderHud(RenderScope scope) {
      this.renderTps(currentTps, scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderTps((double)20.0F, scope);
   }

   private void renderTps(double tps, RenderScope scope) {
      String text = String.format("%.1f TPS", tps);
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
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

   static {
      Arrays.fill(samples, (double)20.0F);
      lastWorldAge = -1L;
      lastRealTime = -1L;
      currentTps = (double)20.0F;
      sampleIndex = 0;
      samplesFilled = 2;
   }
}
