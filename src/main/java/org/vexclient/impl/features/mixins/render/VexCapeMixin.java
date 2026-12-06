package org.vexclient.impl.features.mixins.render;

import java.util.Set;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.vexclient.client.player.VexPlayer;

/**
 * VexClient capes: a player wearing one (as the VexClient server says) gets it as their cape, and as
 * their elytra unless they have one of their own. Every VexClient user sees it.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class VexCapeMixin {

   @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
   private void vex$cape(CallbackInfoReturnable<PlayerSkin> cir) {
      AbstractClientPlayer self = (AbstractClientPlayer)(Object)this;
      PlayerSkin skin = cir.getReturnValue();
      if (skin == null) {
         return;
      }
      VexPlayer vex = VexPlayer.get(self.getName().getString(), self.getUUID());
      if (vex == null || !org.vexclient.impl.cosmetics.VexCapes.has(vex.cape)) {
         return;
      }
      ClientAsset.Texture cape = new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("vexclient", org.vexclient.impl.cosmetics.VexCapes.texture(vex.cape)));
      cir.setReturnValue(new PlayerSkin(skin.body(), cape, skin.elytra() != null ? skin.elytra() : cape, skin.model(), skin.secure()));
   }
}
