package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.ClearWaterMod;

/** Clear Water: water is built with a lower alpha (lava is left alone). Chunks build on several threads. */
@Mixin(FluidRenderer.class)
public class WaterAlphaMixin {
   @Unique
   private static final ThreadLocal<Boolean> vex$water = ThreadLocal.withInitial(() -> false);

   @Inject(method = "tesselate", at = @At("HEAD"))
   private void vex$start(@org.spongepowered.asm.mixin.injection.Coerce Object level, net.minecraft.core.BlockPos pos, @org.spongepowered.asm.mixin.injection.Coerce Object out, net.minecraft.world.level.block.state.BlockState block, FluidState fluid, CallbackInfo ci) {
      vex$water.set(fluid.is(FluidTags.WATER));
   }

   /** The vertex colour is packed ARGB: scale its alpha byte. */
   @ModifyVariable(method = "vertex", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int vex$alpha(int color) {
      if (!vex$water.get()) {
         return color;
      }
      float alpha = ClearWaterMod.waterAlpha();
      if (alpha >= 1.0F) {
         return color;
      }
      int a = Math.round((color >>> 24) * alpha);
      return a << 24 | color & 0xFFFFFF;
   }
}
