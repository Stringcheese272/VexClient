package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.dimension.DimensionType;
import org.vexclient.config.property.BoolProperty;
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

   public SkysMod() {
      super((new ModSpec("Skys", "skys")).description("Swap the sky for one of 18 custom skies").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         sky.named("Sky").description("Which sky to show"),
         sunAndMoon.named("Sun and moon").description("Keep showing the sun and moon over the sky"));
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
