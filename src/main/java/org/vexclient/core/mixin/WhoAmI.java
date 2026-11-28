package org.vexclient.core.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.vexclient.mod.mods.NametagsMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla never draws the nametag of the entity you are viewing from (yourself).
 * With the Nametags mod on, pretend there is no camera entity so your own nametag is shown.
 */
@Mixin({LivingEntityRenderer.class})
public class WhoAmI {
   @ModifyExpressionValue(
      method = {"shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Minecraft;getCameraEntity()Lnet/minecraft/world/entity/Entity;"
      )}
   )
   public Entity vex$showOwnNametag(Entity original) {
      return NametagsMod.showOwnNametag() ? null : original;
   }
}
