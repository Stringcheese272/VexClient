package org.vexclient.impl.features.mixins.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.impl.features.CrystalOptimizer;

/** Crystal Optimizer: counts ticks, and aims clicks past a crystal that's been broken here. */
@Mixin(Minecraft.class)
public abstract class CrystalClickMixin {
   @Inject(method = "tick", at = @At("HEAD"))
   private void vex$crystalTick(CallbackInfo ci) {
      Minecraft mc = (Minecraft)(Object)this;
      if (mc.level != null && !mc.isPaused()) {
         CrystalOptimizer.tick();
      }
   }

   @Inject(method = "startAttack", at = @At("HEAD"))
   private void vex$attackStart(CallbackInfoReturnable<Boolean> cir) {
      CrystalOptimizer.attackStarted((Minecraft)(Object)this);
   }

   @Inject(method = "startAttack", at = @At("RETURN"))
   private void vex$attackEnd(CallbackInfoReturnable<Boolean> cir) {
      CrystalOptimizer.attackEnded((Minecraft)(Object)this);
   }

   @Inject(method = "startUseItem", at = @At("HEAD"))
   private void vex$useStart(CallbackInfo ci) {
      CrystalOptimizer.useStarted((Minecraft)(Object)this);
   }

   @ModifyVariable(method = "startUseItem", at = @At("STORE"), ordinal = 0)
   private ItemStack vex$useHand(ItemStack stack) {
      CrystalOptimizer.handTried((Minecraft)(Object)this, stack);
      return stack;
   }

   @Inject(method = "startUseItem", at = @At("RETURN"))
   private void vex$useEnd(CallbackInfo ci) {
      CrystalOptimizer.useEnded((Minecraft)(Object)this);
   }
}
