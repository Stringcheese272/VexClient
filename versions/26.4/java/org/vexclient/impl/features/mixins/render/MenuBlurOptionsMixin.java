package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.vexclient.impl.ui.Screens;
import org.vexclient.impl.ui.VexScreenFabric;

/** VexClient screens choose their own background blur. Minecraft 26.4 reads the option here. */
@Mixin(Options.class)
public abstract class MenuBlurOptionsMixin {
   @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getMenuBackgroundBlurriness()I"))
   private int vex$useVexBlur(Options options) {
      Screen current = Screens.current();
      if (current instanceof VexScreenFabric vexScreen) {
         return vexScreen.screen.getBackgroundBlur();
      }
      return options.getMenuBackgroundBlurriness();
   }
}
