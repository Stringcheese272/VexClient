package org.vexclient.core.mixin;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.vexclient.config.Theme;
import org.vexclient.impl.ui.RenderScopeImpl;
import org.vexclient.impl.ui.Screens;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Textures;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LoadingOverlay.class)
public abstract class SplashOverlayMixin {
   /**
    * Force Close Loading Screen changes how Minecraft's loading screen finishes a reload; with it
    * installed, Minecraft's own screen runs so resource pack reloads still complete.
    */
   @org.spongepowered.asm.mixin.Unique
   private static final boolean KEEP_VANILLA = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("forcecloseworldloadingscreen");

   @Shadow
   private Minecraft minecraft;
   @Shadow
   private ReloadInstance reload;
   @Shadow
   private long fadeOutStart;
   @Shadow
   private long fadeInStart;
   @Shadow
   @Final
   private boolean fadeIn;
   @Shadow
   @Final
   private Consumer<Optional<Throwable>> onFinish;
   @Shadow
   private float currentProgress;

   // Draws at the start of vanilla's method and skips the rest, instead of replacing it: other mods'
   // hooks into the vanilla code still apply cleanly, so they can't crash the game.
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void vex$render(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (KEEP_VANILLA) {
         return;
      }
      ci.cancel();
      int screenWidth = context.guiWidth();
      int screenHeight = context.guiHeight();
      long currentTime = Util.getMillis();
      if (this.fadeInStart == -1L) {
         this.fadeInStart = currentTime;
      }

      float fadeOutProgress = this.fadeOutStart > -1L ? (float)(currentTime - this.fadeOutStart) / 1000.0F : -1.0F;
      int alpha = fadeOutProgress >= 0.0F ? Mth.ceil((1.0F - Mth.clamp(fadeOutProgress - 1.0F, 0.0F, 1.0F)) * 255.0F) : 255;
      float reloadProgress = this.fadeInStart > -1L ? (float)(currentTime - this.fadeInStart) / 500.0F : -1.0F;
      RenderScope scope = new RenderScopeImpl(context);
      if (fadeOutProgress >= 1.0F) {
         this.renderCurrentScreen(context, mouseX, mouseY, delta);
         int overlayAlpha = this.computeOverlayAlpha(fadeOutProgress - 1.0F);
         scope.drawTexture(Textures.SPLASH, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, Theme.withAlpha(overlayAlpha, -1));
      } else if (this.fadeIn) {
         if (reloadProgress < 1.0F) {
            this.renderCurrentScreen(context, mouseX, mouseY, delta);
         }

         scope.drawTexture(Textures.SPLASH, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, Theme.withAlpha(alpha, -1));
      } else {
         scope.drawTexture(Textures.SPLASH, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, Theme.withAlpha(alpha, -1));
      }

      float u = this.reload.getActualProgress();
      this.currentProgress = Mth.clamp(this.currentProgress * 0.95F + u * 0.050000012F, 0.0F, 1.0F);
      this.drawLogo(scope, screenWidth, screenHeight, alpha);
      this.renderProgressBar(scope, context, screenWidth, screenHeight, alpha);
      if (fadeOutProgress >= 2.0F) {
         Screens.clearOverlay();
      }

      this.handleReloadCompletion(context);
   }

   private void renderCurrentScreen(GuiGraphics context, int mouseX, int mouseY, float delta) {
      if (Screens.current() != null) {
         Screens.current().render(context, mouseX, mouseY, delta);
      }

   }

   private void drawLogo(RenderScope scope, int screenWidth, int screenHeight, int alpha) {
      scope.drawTexture(Textures.LOGO, (screenWidth - 60) / 2, (screenHeight - 60) / 2 - 20, 0.0F, 0.0F, 60, 60, Theme.withAlpha(alpha, -1));
      // The VexClient wordmark under the logo, as on the title screen.
      scope.drawTexture(Textures.LOGO_TEXT, (screenWidth - 98) / 2, screenHeight / 2 + 14, 0.0F, 0.0F, 98, 10, Theme.withAlpha(alpha, -1));
   }

   private void renderProgressBar(RenderScope scope, GuiGraphics context, int screenWidth, int screenHeight, int alpha) {
      // A rounded bar in VexClient's icy blue on a faint track, below the wordmark.
      int width = 140;
      int height = 6;
      int x = (screenWidth - width) / 2;
      int y = screenHeight / 2 + 36;
      scope.drawRoundedRectangle(x, y, width, height, height / 2, Theme.withAlpha(alpha * 40 / 255, -1));
      int filled = Math.min(Math.round(this.currentProgress * width), width);
      if (filled > 0) {
         scope.drawRoundedRectangle(x, y, Math.max(filled, height), height, height / 2, Theme.withAlpha(alpha, 0xFFB9CCE4));
      }
   }

   private int computeOverlayAlpha(float progress) {
      return Mth.ceil((1.0F - Mth.clamp(progress, 0.0F, 1.0F)) * 255.0F);
   }

   private void handleReloadCompletion(GuiGraphics context) {
      float reloadProgress = this.fadeInStart > -1L ? (float)(Util.getMillis() - this.fadeInStart) / 500.0F : -1.0F;
      if (this.fadeOutStart == -1L && this.reload.isDone() && (!this.fadeIn || reloadProgress >= 2.0F)) {
         try {
            this.reload.checkExceptions();
            this.onFinish.accept(Optional.empty());
         } catch (Throwable ex) {
            this.onFinish.accept(Optional.of(ex));
         }

         this.fadeOutStart = Util.getMillis();
         com.mojang.blaze3d.platform.Window window = this.minecraft.getWindow();
         if (Screens.current() != null) {
            Screens.current().init(window.getGuiScaledWidth(), window.getGuiScaledHeight());
         }
      }

   }
}
