package org.vexclient.impl.features;

import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.RandomSource;

/** A block model with nothing in it (used by Hide Plants). Keeps the original's particle texture. */
public final class EmptyBlockModel implements BlockStateModel {
   private final BlockStateModel original;

   public EmptyBlockModel(BlockStateModel original) {
      this.original = original;
   }

   @Override
   public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
   }

   @Override
   public Material.Baked particleMaterial() {
      return this.original.particleMaterial();
   }

   @Override
   public int materialFlags() {
      return this.original.materialFlags();
   }
}
