package org.vexclient.impl.mixins;

import java.io.File;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.Executor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.User;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.game.MinecraftClientRef;
import org.vexclient.common.ref.render.WindowRef;
import org.vexclient.impl.ui.VexScreenFabric;
import org.vexclient.impl.ui.Screens;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.screens.TitleMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({Minecraft.class})
public abstract class MinecraftClientMixin implements MinecraftClientRef {
   @Shadow
   public File gameDirectory;
   @Shadow
   private com.mojang.blaze3d.platform.Window window;
   @Shadow
   private ReloadableResourceManager resourceManager;
   @Shadow
   public Options options;
   @Shadow
   private User user;

   @Shadow
   public abstract void stop();

   public void scheduleStop() {
      this.stop();
   }

   public File getRunDirectory() {
      return this.gameDirectory;
   }

   public InputStream getResource(IdentifierRef identifier) {
      try {
         return ((Resource)this.resourceManager.getResource((Identifier)(Object)identifier).get()).open();
      } catch (Exception var3) {
         return null;
      }
   }

   public WindowRef getWindow() {
      return (WindowRef)(Object)this.window;
   }

   public void setScreen(VexScreen screen) {
      Screens.set(new VexScreenFabric(screen));
   }

   public void setScreen(MinecraftClientRef.MinecraftScreen screen) {
      VexScreenFabric exitTarget = new VexScreenFabric(new TitleMenu());
      switch (screen) {
         case SelectWorld -> Screens.set(new SelectWorldScreen(exitTarget));
         case Multiplayer -> Screens.set(new JoinMultiplayerScreen(exitTarget));
         case Options -> Screens.set(new OptionsScreen(exitTarget, this.options, ((Minecraft)(Object)this).level != null));
         case ModMenu -> org.vexclient.impl.ui.ModMenuCompat.open(exitTarget);
      }

   }

   public String getAccessToken() {
      return this.user == null ? null : this.user.getAccessToken();
   }

   public UUID getUuid() {
      return this.user == null ? null : this.user.getProfileId();
   }

   public String getUsername() {
      return this.user == null ? null : this.user.getName();
   }

   public void onClientStopping(Runnable handler) {
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientLifecycleEvents.ClientStopping)(_o) -> handler.run());
   }

   public void executeOnThread(Runnable runnable) {
      ((Executor)this).execute(runnable);
   }

   public String getPlayerListEntry(UUID uuid) {
      Minecraft client = (Minecraft)(Object)this;
      ClientPacketListener handler = client.getConnection();
      if (handler == null) {
         return null;
      } else {
         PlayerInfo entry = handler.getPlayerInfo(uuid);
         return entry == null ? null : entry.getProfile().name();
      }
   }

   public UUID getPlayerListEntryUUID(String name) {
      Minecraft client = (Minecraft)(Object)this;
      ClientPacketListener handler = client.getConnection();
      if (handler == null) {
         return null;
      } else {
         PlayerInfo entry = handler.getPlayerInfo(name);
         return entry == null ? null : entry.getProfile().id();
      }
   }
}
