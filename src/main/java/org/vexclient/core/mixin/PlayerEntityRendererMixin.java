package org.vexclient.core.mixin;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.vexclient.client.player.Roles;
import org.vexclient.client.player.VexPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AvatarRenderer.class})
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<Player, AvatarRenderState, PlayerModel> {
   protected PlayerEntityRendererMixin() {
      super((EntityRendererProvider.Context)null, (PlayerModel)null, 0.0F);
   }

   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")}
   )
   public <A extends Avatar & ClientAvatarEntity> void updateRenderState(A entity, AvatarRenderState state, float f, CallbackInfo ci) {
      this.vex$applyPlayer(entity, state);
   }

   private void vex$applyPlayer(Entity entity, AvatarRenderState state) {
      if (entity != null) {
         VexPlayer player = VexPlayer.get(entity.getUUID());
         if (player != null && state.nameTag != null) {
            MutableComponent iconText = Component.literal(Roles.getVexIndicator(player)).withStyle((style) -> style.withColor(Roles.getIconColor(player)).withFont(Roles.ICON_FONT).withoutShadow());
            state.nameTag = Component.empty().append(iconText.copy()).append(Component.empty().withStyle(ChatFormatting.RESET)).append(state.nameTag.copy());
         }

         // Totem Pops: " | -3" after the name of anyone who has popped totems.
         Component pops = org.vexclient.mod.mods.TotemPopsMod.nametagSuffix(entity.getUUID());
         if (pops != null && state.nameTag != null) {
            state.nameTag = Component.empty().append(state.nameTag.copy()).append(pops);
         }

      }
   }
}
