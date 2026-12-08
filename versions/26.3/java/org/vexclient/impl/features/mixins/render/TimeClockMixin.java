package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.mod.mods.TimeChangerMod;

/** Time Changer: the client's clocks show the picked time of day. On 26.3 each clock keeps its own ticks. */
@Mixin(ClientClockManager.ClientClockInstance.class)
public abstract class TimeClockMixin {
   @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
   private void vex$time(CallbackInfoReturnable<Long> cir) {
      long v = TimeChangerMod.apply(cir.getReturnValueJ());
      if (v != cir.getReturnValueJ()) {
         cir.setReturnValue(v);
      }
   }
}
