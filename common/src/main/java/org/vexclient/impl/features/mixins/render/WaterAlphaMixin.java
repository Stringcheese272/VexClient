package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.ClearWaterMod;

/** Clear Water: water is built with a lower alpha (lava is left alone). Chunks build on several threads. */
@Mixin(LiquidBlockRenderer.class)
public class WaterAlphaMixin {
   @Unique
   private static final ThreadLocal<Boolean> vex$water = ThreadLocal.withInitial(() -> false);

   @Inject(method = "tesselate", at = @At("HEAD"))
   private void vex$start(BlockAndTintGetter level, BlockPos pos, VertexConsumer out, BlockState block, FluidState fluid, CallbackInfo ci) {
      vex$water.set(fluid.is(FluidTags.WATER));
   }

   @ModifyArg(method = "vertex", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"), index = 3)
   private float vex$alpha(float alpha) {
      return vex$water.get() ? alpha * ClearWaterMod.waterAlpha() : alpha;
   }
}
