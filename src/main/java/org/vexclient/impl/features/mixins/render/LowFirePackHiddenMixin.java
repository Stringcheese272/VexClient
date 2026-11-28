package org.vexclient.impl.features.mixins.render;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.mod.mods.PvpVisualsMod;

/**
 * PvP Visuals: keeps VexClient's Low Fire pack out of the Resource Packs screen, so it can't be
 * turned off or moved there, and keeps it on when the screen saves the pack list.
 */
@Mixin(PackSelectionModel.class)
public abstract class LowFirePackHiddenMixin {
   @Shadow
   @Final
   private List<Pack> selected;

   @Shadow
   @Final
   private List<Pack> unselected;

   @Unique
   private Pack vex$lowFire;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void vex$hideOnOpen(CallbackInfo ci) {
      this.vex$hide();
   }

   @Inject(method = "findNewPacks", at = @At("RETURN"))
   private void vex$hideOnRefresh(CallbackInfo ci) {
      this.vex$hide();
   }

   @Unique
   private void vex$hide() {
      this.selected.removeIf(this::vex$isLowFire);
      this.unselected.removeIf(this::vex$isLowFire);
   }

   @Unique
   private boolean vex$isLowFire(Pack pack) {
      if (PvpVisualsMod.isLowFirePack(pack.getId())) {
         this.vex$lowFire = pack;
         return true;
      }
      return false;
   }

   /** While the screen writes its list to the game, slip the pack back in on top if it should be on. */
   @Inject(method = "updateRepoSelectedList", at = @At("HEAD"))
   private void vex$keepWhileSaving(CallbackInfo ci) {
      if (this.vex$lowFire == null) {
         String id = PvpVisualsMod.lowFirePackId();
         this.vex$lowFire = id == null ? null : Minecraft.getInstance().getResourcePackRepository().getPack(id);
      }
      if (this.vex$lowFire != null && PvpVisualsMod.lowFirePackWanted() && !this.selected.contains(this.vex$lowFire)) {
         this.selected.add(0, this.vex$lowFire);
      }
   }

   @Inject(method = "updateRepoSelectedList", at = @At("RETURN"))
   private void vex$hideAfterSaving(CallbackInfo ci) {
      this.vex$hide();
   }
}
