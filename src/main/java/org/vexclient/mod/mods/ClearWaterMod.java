package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Water becomes see-through (its alpha is lowered as chunks are built) and the water fog is pushed far
 * back. Changing it rebuilds the chunks around you; nothing is reloaded.
 */
public class ClearWaterMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty opacity = Property.integer(30).range(0, 100, 5).unit("%");
   private static final FloatProperty clarity = Property.floatProp(4.0F).range(1.0F, 10.0F, 0.5F).unit("×");
   /** The water alpha the chunks were last built with, and how long the setting has been steady. */
   private static float builtAlpha = 1.0F;
   private static float lastAlpha = 1.0F;
   private static int steadyTicks;

   public ClearWaterMod() {
      super((new ModSpec("Clear Water", "clearwater")).description("Makes water see-through, and lets you see much further underwater").version("v0.2.0").tags("Visuals"),
         enabled.named("Enabled"),
         opacity.named("Water opacity").description("How solid water looks; lower is more see-through"),
         clarity.named("Clarity").description("How much further you can see underwater; 1× is normal"));
   }

   /** How opaque water is drawn (1 = normal). Read by the water renderer while building chunks. */
   public static float waterAlpha() {
      return enabled.value ? opacity.value / 100.0F : 1.0F;
   }

   /** Every tick (from VexClient): once the setting has been steady for half a second, rebuild the chunks. */
   public static void update() {
      float alpha = waterAlpha();
      if (alpha != lastAlpha) {
         // Still changing (a slider being dragged): wait for it to settle.
         lastAlpha = alpha;
         steadyTicks = 0;
         return;
      }
      if (alpha == builtAlpha || ++steadyTicks < 10) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.levelRenderer != null && mc.level != null) {
         mc.levelRenderer.allChanged();
      }
      builtAlpha = alpha;
   }

   /** Underwater: moves the water fog back (fog = environmental start, end, render-distance start, end). */
   static void apply(float[] fog) {
      if (!enabled.value) {
         return;
      }
      fog[0] *= clarity.value;
      fog[1] *= clarity.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
