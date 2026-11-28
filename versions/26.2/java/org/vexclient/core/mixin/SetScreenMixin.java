package org.vexclient.core.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.vexclient.config.Config;
import org.vexclient.impl.ui.VexScreenFabric;
import org.vexclient.ui.screens.TitleMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({net.minecraft.client.gui.Gui.class})
public class SetScreenMixin {
   @ModifyVariable(
      method = {"setScreen"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private Screen replaceTitleScreen(Screen screen) {
      if (Config.vexTitleScreen.value) {
         if (screen instanceof TitleScreen) {
            return new VexScreenFabric(new TitleMenu());
         }

         if (screen == null && Minecraft.getInstance().level == null) {
            return new VexScreenFabric(new TitleMenu());
         }
      }

      return screen;
   }
}
