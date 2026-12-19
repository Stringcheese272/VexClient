package org.vexclient.impl.features.mixins.entity;

import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.impl.features.CrystalOptimizer;

/** Crystal Optimizer: while aiming past a broken crystal, entity searches don't see it. */
@Mixin(Level.class)
public abstract class CrystalEntitiesMixin {
   @ModifyVariable(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("HEAD"), argsOnly = true)
   private Predicate<? super Entity> vex$skipBroken(Predicate<? super Entity> predicate) {
      return (Object)this instanceof ClientLevel ? CrystalOptimizer.lookingPast(predicate) : predicate;
   }
}
