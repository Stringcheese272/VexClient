package org.vexclient.platform.neoforge;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.vexclient.platform.Platform;

public class NeoForgePlatform implements Platform {
   // Key bindings and packets are only accepted during their registration events, which come after
   // VexClient starts: they wait here until then.
   private static final List<KeyMapping> KEYS = new ArrayList<>();
   private static final List<Consumer<PayloadRegistrar>> PAYLOADS = new ArrayList<>();

   static void attach(IEventBus modBus) {
      modBus.addListener(RegisterKeyMappingsEvent.class, e -> {
         java.util.Set<KeyMapping.Category> added = new java.util.HashSet<>();
         for (KeyMapping k : KEYS) {
            if (added.add(k.getCategory())) {
               e.registerCategory(k.getCategory());
            }
            e.register(k);
         }
      });
      modBus.addListener(RegisterPayloadHandlersEvent.class, e -> {
         // Optional: servers without VexClient's channels are fine.
         PayloadRegistrar r = e.registrar("1").optional();
         for (Consumer<PayloadRegistrar> p : PAYLOADS) {
            p.accept(r);
         }
      });
   }

   @Override
   public String loader() {
      return "neoforge";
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
         NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class, e -> run.accept(Minecraft.getInstance()));
      } else {
         NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> run.accept(Minecraft.getInstance()));
      }
   }

   @Override
   public void onClientStopping(Runnable run) {
      NeoForge.EVENT_BUS.addListener(GameShuttingDownEvent.class, e -> run.run());
   }

   @Override
   public void onItemTooltip(TooltipHook hook) {
      NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, e -> hook.add(e.getItemStack(), e.getFlags(), e.getToolTip()));
   }

   @Override
   public void onDisconnect(Runnable run) {
      NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> run.run());
   }

   @Override
   public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
      // NeoForge runs play handlers on the game thread.
      PAYLOADS.add(r -> r.playToClient(type, cast(codec), (payload, context) -> handler.accept(payload)));
   }

   @Override
   public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
      PAYLOADS.add(r -> r.playToServer(type, cast(codec), (payload, context) -> {
      }));
   }

   @SuppressWarnings("unchecked")
   private static <T> StreamCodec<RegistryFriendlyByteBuf, T> cast(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
      return (StreamCodec<RegistryFriendlyByteBuf, T>) codec;
   }

   @Override
   public boolean canSend(CustomPacketPayload.Type<?> type) {
      var c = Minecraft.getInstance().getConnection();
      return c != null && c.hasChannel(type);
   }

   @Override
   public void send(CustomPacketPayload payload) {
      ClientPacketDistributor.sendToServer(payload);
   }
}
