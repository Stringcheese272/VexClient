package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.SaturationGfx;
import org.vexclient.mod.mods.SaturationMod;

/** Saturation: AppleSkin's overlays on the hunger bar and hearts. */
@Mixin(Gui.class)
public class FoodOverlayMixin {
   @Inject(method = "renderFood", at = @At("HEAD"))
   private void vex$exhaustion(GuiGraphics graphics, Player player, int top, int right, CallbackInfo ci) {
      SaturationMod.preFood(player, top, right, new SaturationGfx(graphics));
   }

   @Inject(method = "renderFood", at = @At("RETURN"))
   private void vex$saturation(GuiGraphics graphics, Player player, int top, int right, CallbackInfo ci) {
      SaturationMod.postFood(player, top, right, ((Gui)(Object)this).getGuiTicks(), new SaturationGfx(graphics));
   }

   @Inject(method = "renderHearts", at = @At("RETURN"))
   private void vex$health(GuiGraphics graphics, Player player, int left, int top, int rowHeight, int regenIndex, float maxHealth, int lastHealth, int health, int absorption, boolean blinking, CallbackInfo ci) {
      SaturationMod.postHearts(player, left, top, ((Gui)(Object)this).getGuiTicks(), new SaturationGfx(graphics));
   }
}
