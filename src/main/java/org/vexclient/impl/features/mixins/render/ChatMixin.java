package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.vexclient.mod.mods.ChatMod;

/** Chat: timestamps on new messages and a longer history. */
@Mixin(ChatComponent.class)
public class ChatMixin {
   @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private Component vex$timestamp(Component message) {
      return ChatMod.decorate(message);
   }

   @ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
   private int vex$history(int vanilla) {
      return ChatMod.historyLimit(vanilla);
   }
}
