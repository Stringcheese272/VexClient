package org.vexclient.platform.forge;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import org.vexclient.platform.Platform;

public class ForgePlatform implements Platform {
   private static final List<KeyMapping> KEYS = new ArrayList<>();

   static void attach(BusGroup modBus) {
      RegisterKeyMappingsEvent.getBus(modBus).addListener(e -> {
         for (KeyMapping k : KEYS) {
            e.register(k);
         }
      });
   }

   @Override
   public String loader() {
      return "forge";
   }

   @Override
   public Path gameDir() {
      return FMLPaths.GAMEDIR.get();
   }

   @Override
   public Path configDir() {
      return FMLPaths.CONFIGDIR.get();
   }

   @Override
   public boolean isModLoaded(String id) {
      return ModList.get().isLoaded(id);
   }

   @Override
   public String modVersion(String id) {
      return ModList.get().getModContainerById(id).map(c -> c.getModInfo().getVersion().toString()).orElse("");
   }

   @Override
   public KeyMapping registerKey(KeyMapping key) {
      KEYS.add(key);
      return key;
   }

   @Override
   public void onClientTick(boolean start, Consumer<Minecraft> run) {
      if (start) {
         TickEvent.ClientTickEvent.Pre.BUS.addListener(e -> run.accept(Minecraft.getInstance()));
      } else {
         TickEvent.ClientTickEvent.Post.BUS.addListener(e -> run.accept(Minecraft.getInstance()));
      }
   }

   @Override
   public void onClientStopping(Runnable run) {
      GameShuttingDownEvent.BUS.addListener(e -> run.run());
   }

   @Override
   public void onItemTooltip(TooltipHook hook) {
      ItemTooltipEvent.BUS.addListener(e -> hook.add(e.getItemStack(), e.getFlags(), e.getToolTip()));
   }

   @Override
   public void onDisconnect(Runnable run) {
      ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(e -> run.run());
   }

   // Forge's networking needs channels made while mods load; VexClient's two server features (crystal
   // opt-out, saturation sync) come from Fabric server mods, so on Forge they simply stay off.
   @Override
   public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
   }

   @Override
   public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
   }

   @Override
   public boolean canSend(CustomPacketPayload.Type<?> type) {
      return false;
   }

   @Override
   public void send(CustomPacketPayload payload) {
   }
}
