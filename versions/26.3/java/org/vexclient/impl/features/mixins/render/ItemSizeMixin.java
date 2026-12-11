package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.ItemSizeMod;

/** Item Size: moves and scales the held item once it's in place in front of you. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class ItemSizeMixin {
   @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
   private void vex$itemSize(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
      if (ItemSizeMod.active()) {
         poseStack.translate(ItemSizeMod.x(arm == HumanoidArm.RIGHT), ItemSizeMod.y(), ItemSizeMod.z());
         float size = ItemSizeMod.size();
         poseStack.scale(size, size, size);
      }
   }
}
