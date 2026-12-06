package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.client.player.VexPlayer;
import org.vexclient.impl.cosmetics.CosmeticHolder;
import org.vexclient.impl.cosmetics.CosmeticLayer;

/** Adds the hats / wings / pets layer to the player renderer, and tells it what each player wears. */
@Mixin(AvatarRenderer.class)
public abstract class CosmeticRendererMixin {
   @SuppressWarnings({"unchecked", "rawtypes"})
   @Inject(method = "<init>", at = @At("TAIL"))
   private void vex$addCosmetics(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
      ((LivingEntityRendererInvoker)(Object)this).vex$addLayer(new CosmeticLayer((AvatarRenderer)(Object)this));
   }

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL"))
   private void vex$outfit(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
      org.vexclient.mod.mods.NoArmorMod.strip(entity, state);
      CosmeticHolder holder = (CosmeticHolder)state;
      if (entity instanceof Player player) {
         VexPlayer vex = VexPlayer.get(player.getName().getString(), player.getUUID());
         if (vex != null) {
            holder.vex$setOutfit(vex.hat, vex.wings, vex.pet, vex.pet2);
            return;
         }
      }
      holder.vex$setOutfit(null, null, null, null);
   }
}
