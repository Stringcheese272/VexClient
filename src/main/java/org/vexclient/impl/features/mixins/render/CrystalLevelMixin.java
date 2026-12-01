package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.impl.features.CrystalOptimizer;

/** Crystal Optimizer: hides broken crystals and hears when the server has caught up. */
@Mixin(ClientLevel.class)
public abstract class CrystalLevelMixin implements CrystalOptimizer.SequencedLevel {
   @Shadow
   @Final
   private BlockStatePredictionHandler blockStatePredictionHandler;

   public int vex$blockSequence() {
      return this.blockStatePredictionHandler.currentSequence();
   }

   @Inject(method = "entitiesForRendering", at = @At("RETURN"), cancellable = true)
   private void vex$hideBroken(CallbackInfoReturnable<Iterable<Entity>> cir) {
      Iterable<Entity> shown = CrystalOptimizer.forRendering(cir.getReturnValue());
      if (shown != cir.getReturnValue()) {
         cir.setReturnValue(shown);
      }
   }

   @Inject(method = "handleBlockChangedAck", at = @At("HEAD"))
   private void vex$acked(int sequence, CallbackInfo ci) {
      CrystalOptimizer.acknowledged(sequence);
   }
}
