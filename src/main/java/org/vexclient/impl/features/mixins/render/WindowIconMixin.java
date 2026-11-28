package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.server.packs.PackResources;
import org.vexclient.impl.ui.WindowIcon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uses the Vex icon for the game window instead of Minecraft's. */
@Mixin(Window.class)
public abstract class WindowIconMixin {
   @Shadow
   public abstract long handle();

   @Inject(method = "setIcon", at = @At("HEAD"), cancellable = true)
   private void vex$setVexIcon(PackResources resources, IconSet icons, CallbackInfo ci) {
      if (WindowIcon.apply(this.handle())) {
         ci.cancel();
      }
   }
}
