package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import org.vexclient.mod.mods.BossBarMod;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws boss bars in the Boss Bar HUD's custom colors instead of the vanilla bar sprites. */
@Mixin(BossHealthOverlay.class)
public abstract class BossBarTextureMixin {
   @Shadow
   @Final
   private static Identifier[] BAR_BACKGROUND_SPRITES;

   @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;I[Lnet/minecraft/resources/Identifier;[Lnet/minecraft/resources/Identifier;)V", at = @At("HEAD"), cancellable = true)
   private void vex$customBar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event, int width, Identifier[] bars, Identifier[] overlays, CallbackInfo ci) {
      if (BossBarMod.drawCustom(graphics::fill, x, y, width, bars == BAR_BACKGROUND_SPRITES)) {
         ci.cancel();
      }
   }
}
