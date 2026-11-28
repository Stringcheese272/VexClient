package org.vexclient.impl.features;

import java.util.List;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;

/** A block model with nothing in it (used by Hide Plants). Keeps the original's particle texture. */
public final class EmptyBlockModel implements BlockStateModel {
   private final BlockStateModel original;

   public EmptyBlockModel(BlockStateModel original) {
      this.original = original;
   }

   @Override
   public void collectParts(RandomSource random, List<BlockModelPart> parts) {
   }

   @Override
   public TextureAtlasSprite particleIcon() {
      return this.original.particleIcon();
   }
}
