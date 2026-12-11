package org.vexclient.impl.provider;

import java.awt.image.BufferedImage;
import java.util.UUID;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.world.entity.player.PlayerSkin;
import org.vexclient.common.provider.VexProvider;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.game.MinecraftClientRef;
import org.vexclient.core.VexClient;

public class VexProviderImpl implements VexProvider {
   private Supplier<Identifier> playerSkin;
   private static final SystemToast.SystemToastId WARNING_TOAST = new SystemToast.SystemToastId(15000L);

   public MinecraftClientRef getClient() {
      return (MinecraftClientRef)VexClient.client;
   }

   public void playClickSound() {
      VexClient.client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   public void logInfo(String message) {
      VexClient.LOGGER.info(message);
   }

   public void logError(String message) {
      VexClient.LOGGER.error(message);
   }

   public void logError(String message, Throwable throwable) {
      VexClient.LOGGER.error(message, throwable);
   }

   public IdentifierRef getPlayerSkin() {
      if (this.playerSkin == null) {
         Minecraft client = Minecraft.getInstance();
         Supplier<PlayerSkin> textures = client.getSkinManager().createLookup(client.getGameProfile(), false);
         this.playerSkin = () -> ((PlayerSkin)textures.get()).body().texturePath();
      }

      return (IdentifierRef)(Object)this.playerSkin.get();
   }

   public String getModVersion() {
      return (String)FabricLoader.getInstance().getModContainer("vexclient").map((mod) -> mod.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
   }

   public void showWarning(String title, String message) {
      org.vexclient.ui.Toasts.info(title, message);
   }

   public void registerBufferedImageTexture(IdentifierRef i, BufferedImage bi) {
      Identifier id = (Identifier)(Object)i;
      try {
         int width = bi.getWidth();
         int height = bi.getHeight();
         com.mojang.blaze3d.platform.NativeImage image = new com.mojang.blaze3d.platform.NativeImage(com.mojang.blaze3d.platform.NativeImage.Format.RGBA, width, height, false);
         for (int y = 0; y < height; ++y) {
            for (int x = 0; x < width; ++x) {
               image.setPixel(x, y, bi.getRGB(x, y));
            }
         }
         Runnable register = () -> VexClient.client.getTextureManager().register(id, new net.minecraft.client.renderer.texture.DynamicTexture(id::toString, image));
         if (VexClient.client.isSameThread()) {
            register.run();
         } else {
            VexClient.client.execute(register);
         }
      } catch (Exception e) {
         VexClient.LOGGER.error("Failed to register texture: {}", id, e);
      }
   }

   public void releaseTexture(IdentifierRef i) {
      if (VexClient.client == null) {
         return;
      }
      Identifier id = (Identifier)(Object)i;
      if (VexClient.client.isSameThread()) {
         VexClient.client.getTextureManager().release(id);
      } else {
         // Textures can only be freed on the render thread.
         VexClient.client.execute(() -> VexClient.client.getTextureManager().release(id));
      }
   }
}
