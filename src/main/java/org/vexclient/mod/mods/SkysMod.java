package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.dimension.DimensionType;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Replaces the Overworld sky with one of VexClient's skyboxes. */
public class SkysMod extends Mod {
   /** Folder names under textures/sky, in the same order as the choices below. */
   public static final String[] IDS = {"vex", "sunset", "aurora", "nebula", "deepspace", "ocean", "crimson", "mint", "golden", "midnight", "twilight", "storm", "candy", "galaxy", "arctic", "synthwave", "dawn", "toxic"};
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty sky = Property.select(0, "Vex", "Sunset", "Northern Lights", "Nebula", "Deep Space", "Ocean", "Crimson", "Mint", "Golden Hour", "Midnight", "Twilight", "Storm", "Cotton Candy", "Galaxy", "Arctic", "Synthwave", "Dawn", "Toxic");
   private static final BoolProperty sunAndMoon = Property.bool(true);
   private static final BoolProperty animated = Property.bool(true);
   private static final FloatProperty animSpeed = Property.floatProp(1.0F).range(0.1F, 3.0F, 0.1F).unit("x");
   private static final FloatProperty animStrength = Property.floatProp(1.0F).range(0.1F, 1.5F, 0.05F);
   private static final SelectProperty clouds = Property.select(0, "Match sky", "Vanilla", "Hidden");
   /** Average color of each sky above the horizon, same order as IDS; clouds are tinted toward it. */
   private static final int[] SKY_COLORS = {0x393776, 0x86557D, 0x11272E, 0x1B0D2A, 0x0E0F16, 0x7AB8F2, 0x601316, 0x74C7BD, 0xBAA58F, 0x0D1731, 0x544A8A, 0x434A52, 0xDAC9F4, 0x201B2E, 0xB4DCF1, 0x4D1B66, 0xCED6E9, 0x214F1D};
   private static final long START = System.nanoTime();

   public SkysMod() {
      super((new ModSpec("Skys", "skys")).description("Swap the sky for one of 18 custom skies, some of them animated").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         sky.named("Sky").description("Which sky to show"),
         sunAndMoon.named("Sun and moon").description("Keep showing the sun and moon over the sky"),
         animated.named("Animated").description("Animate Northern Lights (moving aurora, twinkling and shooting stars), Galaxy, Nebula and Storm"),
         animSpeed.named("Animation speed").description("How fast the animated skies move"),
         animStrength.named("Animation strength").description("How strong the animation effects are"),
         clouds.named("Clouds").description("Tint Minecraft's clouds to match the sky, keep them vanilla, or hide them"));
   }

   /**
    * Whether the custom sky replaces the sky right now: in every dimension, including the Nether and
    * the End, and servers' own worlds.
    */
   public static boolean active() {
      Minecraft mc = Minecraft.getInstance();
      return enabled.value && mc.level != null;
   }

   /**
    * The sky type the game should draw this frame. Places with no sky (the Nether) get a normal sky
    * while Skys is on, so there's a sky for the custom one to replace.
    */
   public static DimensionType.Skybox skyboxFor(DimensionType.Skybox skybox) {
      return active() && skybox == DimensionType.Skybox.NONE ? DimensionType.Skybox.OVERWORLD : skybox;
   }

   public static boolean hideSunAndMoon() {
      return active() && !sunAndMoon.value;
   }

   /**
    * Which animation the shader plays for the chosen sky: 0 none, 1 northern lights, 2 galaxy,
    * 3 nebula, 4 storm.
    */
   public static int animation() {
      if (!animated.value) {
         return 0;
      }
      switch (skyId()) {
         case "aurora":
            return 1;
         case "galaxy":
            return 2;
         case "nebula":
            return 3;
         case "storm":
            return 4;
         default:
            return 0;
      }
   }

   /** Animation clock, in seconds, scaled by the speed setting and kept small for the shader. */
   public static float animationTime() {
      double seconds = (System.nanoTime() - START) / 1.0E9 * animSpeed.value;
      return (float)(seconds % 7200.0);
   }

   public static float animationStrength() {
      return animStrength.value;
   }

   /** Whether Minecraft's clouds should not be drawn at all. */
   public static boolean hideClouds() {
      return active() && clouds.value == 2;
   }

   /**
    * The cloud color to use instead of vanilla's. Vanilla's color carries the time-of-day and
    * weather brightness, so it's multiplied by a tint taken from the sky: its hue, and darker for
    * dark skies so night-style skies don't get bright white clouds.
    */
   public static int cloudColor(int vanilla) {
      if (!active() || clouds.value != 0) {
         return vanilla;
      }
      int skyColor = SKY_COLORS[Math.max(0, Math.min(SKY_COLORS.length - 1, sky.value))];
      float r = (skyColor >> 16 & 255) / 255.0F;
      float g = (skyColor >> 8 & 255) / 255.0F;
      float b = (skyColor & 255) / 255.0F;
      float max = Math.max(0.01F, Math.max(r, Math.max(g, b)));
      float brightness = 0.4F + 0.6F * Math.min(1.0F, max / 0.8F);
      float tr = (0.45F + 0.55F * r / max) * brightness;
      float tg = (0.45F + 0.55F * g / max) * brightness;
      float tb = (0.45F + 0.55F * b / max) * brightness;
      int vr = (int)((vanilla >> 16 & 255) * tr);
      int vg = (int)((vanilla >> 8 & 255) * tg);
      int vb = (int)((vanilla & 255) * tb);
      return vanilla & 0xFF000000 | vr << 16 | vg << 8 | vb;
   }

   public static String skyId() {
      return IDS[Math.max(0, Math.min(IDS.length - 1, sky.value))];
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
