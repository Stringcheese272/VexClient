package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.vexclient.impl.features.EmptyBlockModel;
import org.vexclient.mod.mods.HidePlantsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hide Plants: gives hidden plants an empty model, so chunks are built without them.
 * Sodium looks models up here too.
 */
@Mixin(BlockModelShaper.class)
public abstract class HidePlantsMixin {
   @Inject(method = "getBlockModel", at = @At("RETURN"), cancellable = true)
   private void vex$hidePlant(BlockState state, CallbackInfoReturnable<BlockStateModel> cir) {
      if (HidePlantsMod.shouldHide(state)) {
         cir.setReturnValue(new EmptyBlockModel(cir.getReturnValue()));
      }
   }
}
