package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.DeltaTracker;
import org.vexclient.impl.ui.RenderScopeImpl;
import org.vexclient.impl.ui.VexScreenFabric;
import org.vexclient.impl.ui.Screens;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModManager;
import org.vexclient.core.VexClient;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.screens.ShiftMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({net.minecraft.client.gui.Gui.class})
public class RenderMixin {
   @Inject(
      method = {"extractChat"},
      at = {@At("TAIL")}
   )
   public void renderMods(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      Font textRenderer = VexClient.client.font;
      if (textRenderer != null) {
         Screen var6 = Screens.current();
         if (var6 instanceof VexScreenFabric) {
            VexScreenFabric f = (VexScreenFabric)var6;
            if (f.screen instanceof ShiftMenu) {
               return;
            }
         }

         RenderScope scope = new RenderScopeImpl(context);

         for(Mod feature : ModManager.ENABLED_MODS) {
            if (feature.isEnabled()) {
               if (feature instanceof HudMod) {
                  HudMod hud = (HudMod)feature;
                  ModLayout dim = hud.getDimensions();
                  scope.getMatrixStack().push();
                  scope.getMatrixStack().translate((float)dim.x.value, (float)dim.y.value);
                  scope.getMatrixStack().scale(dim.scale.value, dim.scale.value);
                  if (dim.renderBackground && hud.showBackground()) {
                     scope.drawRoundedRectangle(0, 0, dim.width, dim.height, dim.radius.value, dim.bgColor.value);
                  }

                  hud.renderHud(scope);
                  scope.getMatrixStack().pop();
               } else {
                  feature.render(scope);
               }
            }
         }

         org.vexclient.clips.Clips.renderIndicator(scope, VexClient.client.getWindow().getGuiScaledWidth());
         // Over a VexClient menu the menu draws the notifications itself, on top.
         if (!(Screens.current() instanceof VexScreenFabric)) {
            org.vexclient.ui.Toasts.render(scope, VexClient.client.getWindow().getGuiScaledWidth(), 24); // below the clip REC badge
         }

      }
   }
}
