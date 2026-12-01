package org.vexclient.impl.features.mixins.entity;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.EndCrystalItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.impl.features.CrystalOptimizer;

/** Crystal Optimizer: a crystal that's been broken here doesn't stop a new one going in its place. */
@Mixin(EndCrystalItem.class)
public abstract class CrystalPlaceMixin {
   @ModifyVariable(method = "useOn", at = @At("STORE"), ordinal = 0)
   private List<Entity> vex$ignoreBroken(List<Entity> inTheWay) {
      return CrystalOptimizer.withoutHidden(inTheWay);
   }
}
