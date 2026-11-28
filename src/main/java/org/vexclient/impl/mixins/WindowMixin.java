package org.vexclient.impl.mixins;

import org.vexclient.common.ref.render.WindowRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({com.mojang.blaze3d.platform.Window.class})
public abstract class WindowMixin implements WindowRef {
   @Shadow
   public abstract int getScreenWidth();

   @Shadow
   public abstract int getScreenHeight();

   @Shadow
   public abstract int getWidth();

   @Shadow
   public abstract int getHeight();

   public int getWindowWidth() {
      return this.getScreenWidth();
   }

   public int getWindowHeight() {
      return this.getScreenHeight();
   }

   public int getFramebufferWidth() {
      return this.getWidth();
   }

   public int getFramebufferHeight() {
      return this.getHeight();
   }
}
