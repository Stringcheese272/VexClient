package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import org.vexclient.mod.VanillaHudMod;
import org.vexclient.mod.mods.ActionBarMod;
import org.vexclient.mod.mods.BossBarMod;
import org.vexclient.mod.mods.HotbarMod;
import org.vexclient.mod.mods.ScoreboardMod;
import org.vexclient.mod.mods.StatusEffectsMod;
import org.vexclient.mod.mods.TitleMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves the hotbar, action bar and boss bars to where their HUDs are placed, and hides the vanilla
 * sidebar while the Scoreboard HUD draws its own.
 */
@Mixin(Gui.class)
public abstract class VanillaHudMixin {
   private static void vex$begin(VanillaHudMod mod, GuiGraphics graphics) {
      if (mod != null) {
         mod.begin(graphics);
      }
   }

   private static void vex$end(VanillaHudMod mod, GuiGraphics graphics) {
      if (mod != null) {
         mod.end(graphics);
      }
   }

   @Inject(method = "renderItemHotbar", at = @At("HEAD"))
   private void vex$hotbarBegin(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$begin(HotbarMod.INSTANCE, graphics);
   }

   @Inject(method = "renderItemHotbar", at = @At("RETURN"))
   private void vex$hotbarEnd(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$end(HotbarMod.INSTANCE, graphics);
   }

   @Inject(method = "renderOverlayMessage", at = @At("HEAD"))
   private void vex$actionBarBegin(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$begin(ActionBarMod.INSTANCE, graphics);
   }

   @Inject(method = "renderOverlayMessage", at = @At("RETURN"))
   private void vex$actionBarEnd(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$end(ActionBarMod.INSTANCE, graphics);
   }

   @Inject(method = "renderBossOverlay", at = @At("HEAD"))
   private void vex$bossBarBegin(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$begin(BossBarMod.INSTANCE, graphics);
   }

   @Inject(method = "renderBossOverlay", at = @At("RETURN"))
   private void vex$bossBarEnd(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$end(BossBarMod.INSTANCE, graphics);
   }

   @Inject(method = "renderTitle", at = @At("HEAD"))
   private void vex$titleBegin(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$begin(TitleMod.INSTANCE, graphics);
   }

   @Inject(method = "renderTitle", at = @At("RETURN"))
   private void vex$titleEnd(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      vex$end(TitleMod.INSTANCE, graphics);
   }

   @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
   private void vex$hideVanillaScoreboard(GuiGraphics graphics, Objective objective, CallbackInfo ci) {
      if (ScoreboardMod.replacesVanilla()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
   private void vex$hideVanillaEffects(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
      if (StatusEffectsMod.hidesVanilla()) {
         ci.cancel();
      }
   }}
