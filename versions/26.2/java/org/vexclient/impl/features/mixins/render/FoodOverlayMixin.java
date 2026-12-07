package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.features.SaturationGfx;
import org.vexclient.mod.mods.SaturationMod;

/** Saturation: AppleSkin's overlays on the hunger bar and hearts. */
@Mixin(Hud.class)
public class FoodOverlayMixin {
   @Inject(method = "extractFood", at = @At("HEAD"))
   private void vex$exhaustion(GuiGraphicsExtractor graphics, Player player, int top, int right, CallbackInfo ci) {
      SaturationMod.preFood(player, top, right, new SaturationGfx(graphics));
   }

   @Inject(method = "extractFood", at = @At("RETURN"))
   private void vex$saturation(GuiGraphicsExtractor graphics, Player player, int top, int right, CallbackInfo ci) {
      SaturationMod.postFood(player, top, right, ((Hud)(Object)this).getGuiTicks(), new SaturationGfx(graphics));
   }

   @Inject(method = "extractHearts", at = @At("RETURN"))
   private void vex$health(GuiGraphicsExtractor graphics, Player player, int left, int top, int rowHeight, int regenIndex, float maxHealth, int lastHealth, int health, int absorption, boolean blinking, CallbackInfo ci) {
      SaturationMod.postHearts(player, left, top, ((Hud)(Object)this).getGuiTicks(), new SaturationGfx(graphics));
   }
}
