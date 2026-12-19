package org.vexclient.impl.mixins;

import net.minecraft.world.item.ItemStack;
import org.vexclient.common.ref.game.ItemStackRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({ItemStack.class})
public abstract class ItemStackMixin implements ItemStackRef {
   @Shadow
   public abstract boolean isEmpty();

   @Shadow
   public abstract int getMaxDamage();

   @Shadow
   public abstract int getDamageValue();

   public boolean isEmptyStack() {
      return this.isEmpty();
   }

   public int getMaxItemDamage() {
      return this.getMaxDamage();
   }

   public int getItemDamage() {
      return this.getDamageValue();
   }
}
