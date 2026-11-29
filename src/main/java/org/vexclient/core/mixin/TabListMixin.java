package org.vexclient.core.mixin;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.vexclient.client.player.Roles;
import org.vexclient.client.player.VexPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerInfo.class})
public abstract class TabListMixin {
   @Inject(
      method = {"getTabListDisplayName"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void vex$addVexIcon(CallbackInfoReturnable<Component> cir) {
      PlayerInfo entry = (PlayerInfo)(Object)this;
      GameProfile profile = entry.getProfile();
      String name = profile.name();
      UUID uuid = profile.id();
      VexPlayer vexPlayer = VexPlayer.get(name, uuid);
      if (vexPlayer != null) {
         Component displayName = (Component)cir.getReturnValue();
         if (displayName == null) {
            displayName = PlayerTeam.formatNameForTeam(entry.getTeam(), Component.literal(name));
         }

         cir.setReturnValue(Component.empty().append(Component.literal(Roles.getVexIndicator(vexPlayer)).withStyle((style) -> style.withColor(Roles.getIconColor(vexPlayer)).withFont(Roles.ICON_FONT).withoutShadow())).append(displayName));
      }
   }
}
