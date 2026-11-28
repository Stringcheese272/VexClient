package org.vexclient.mod.mods;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Stops grass, ferns and flowers from being drawn, for a clearer view. */
public class HidePlantsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty hideGrass = Property.bool(true);
   private static final BoolProperty hideFlowers = Property.bool(true);
   private static Set<Block> grass;
   private static String lastState = "";

   public HidePlantsMod() {
      super((new ModSpec("Hide Plants", "hideplants")).description("Hides grass, ferns and flowers").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         hideGrass.named("Grass & ferns").description("Hide grass, ferns, dry grass, bushes and seagrass"),
         hideFlowers.named("Flowers").description("Hide small and tall flowers"));
   }

   private static Set<Block> grass() {
      if (grass == null) {
         grass = Set.of(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.DEAD_BUSH, Blocks.BUSH,
            Blocks.SHORT_DRY_GRASS, Blocks.TALL_DRY_GRASS, Blocks.FIREFLY_BUSH, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS);
      }
      return grass;
   }

   /** Whether this block should not be drawn. */
   public static boolean shouldHide(BlockState state) {
      if (!enabled.value) {
         return false;
      }
      Block block = state.getBlock();
      if (hideGrass.value && grass().contains(block)) {
         return true;
      }
      return hideFlowers.value && (block instanceof FlowerBlock || block instanceof DoublePlantBlock && !grass().contains(block));
   }

   /** Chunks are built once, so they have to be rebuilt when what's hidden changes. */
   private static void refreshIfChanged() {
      String state = enabled.value + "/" + hideGrass.value + "/" + hideFlowers.value;
      if (!state.equals(lastState)) {
         lastState = state;
         if (VexClient.client.levelRenderer != null && VexClient.client.level != null) {
            VexClient.client.levelRenderer.allChanged();
         }
      }
   }

   public void tick() {
      refreshIfChanged();
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      VexClient.client.execute(HidePlantsMod::refreshIfChanged);
   }
}
