package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.CrossbowTintHolder;
import org.vexclient.mod.mods.CrossbowTweaksMod;

/** Crossbow Tweaks: works out an item's charge color when Minecraft prepares to draw it. */
@Mixin(ItemModelResolver.class)
public abstract class CrossbowTintResolverMixin {
   @Inject(method = "appendItemLayers", at = @At("HEAD"))
   private void vex$chargeTint(ItemStackRenderState output, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
      ((CrossbowTintHolder)output).vex$setTint(CrossbowTweaksMod.tintFor(stack, owner));
   }
}
