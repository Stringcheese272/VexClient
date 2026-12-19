package org.vexclient.mod.mods;

import org.joml.Vector4f;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Moves the fog at the edge of your view further away or closer, recolours it, and can clear biome fog. */
public class FogCustomizerMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final FloatProperty distance = Property.floatProp(1.0F).range(0.25F, 4.0F, 0.05F).unit("×");
   private static final BoolProperty noEnvironment = Property.bool(false);
   private static final BoolProperty customColor = Property.bool(false);
   private static final ColorProperty color = Property.color(0xFFB4C8E6);

   public FogCustomizerMod() {
      super((new ModSpec("Fog Customizer", "fogcustomizer")).description("Change how far away fog starts, and its color").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         distance.named("Distance").description("How far the fog at the edge of your view is pushed out; 1× is normal"),
         noEnvironment.named("Clear thick fog").description("Remove the thick fog of the Nether, rain and some biomes (not underwater)"),
         customColor.named("Custom color").description("Paint the fog your own color"),
         color.named("Color").description("The fog's color when Custom color is on"));
   }

   /** The fog distances [environmental start, end, render-distance start, end] as they'll be drawn. */
   public static void apply(float[] fog, Vector4f fogColor) {
      // Also runs while the game is still being built (the fog renderer is made in its constructor),
      // before VexClient has started on NeoForge and Forge.
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      boolean underwater = mc != null && mc.player != null && mc.player.isUnderWater();
      if (underwater) {
         ClearWaterMod.apply(fog);
      }
      if (!enabled.value) {
         return;
      }
      fog[2] *= distance.value;
      fog[3] *= distance.value;
      if (noEnvironment.value && !underwater) {
         fog[0] = Math.max(fog[0], fog[2]);
         fog[1] = Math.max(fog[1], fog[3]);
      }
      if (customColor.value) {
         int c = color.value;
         fogColor.set((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, fogColor.w);
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
