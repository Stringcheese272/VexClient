package org.vexclient.platform.fabric;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.vexclient.platform.Platform;

public class FabricPlatform implements Platform {
   @Override
   public String loader() {
      return "fabric";
   }

   @Override
   public Path gameDir() {
      return FabricLoader.getInstance().getGameDir();
   }

   @Override
   public Path configDir() {
      return FabricLoader.getInstance().getConfigDir();
   }

   @Override
   public boolean isModLoaded(String id) {
      return FabricLoader.getInstance().isModLoaded(id);
   }

   @Override
   public String modVersion(String id) {
      return FabricLoader.getInstance().getModContainer(id).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
   }

   @Override
   public KeyMapping registerKey(KeyMapping key) {
      return KeyMappingHelper.registerKeyMapping(key);
   }

   @Override
   public void onClientTick(boolean start, Consumer<Minecraft> run) {
      if (start) {
         ClientTickEvents.START_CLIENT_TICK.register(run::accept);
      } else {
         ClientTickEvents.END_CLIENT_TICK.register(run::accept);
      }
   }

   @Override
   public void onClientStopping(Runnable run) {
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> run.run());
   }

   @Override
   public void onItemTooltip(TooltipHook hook) {
      ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> hook.add(stack, flag, lines));
   }

   @Override
   public void onDisconnect(Runnable run) {
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> run.run());
   }

   @Override
   public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {
      PayloadTypeRegistry.clientboundPlay().register(type, codec);
      ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> context.client().execute(() -> handler.accept(payload)));
   }

   @Override
   public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
      PayloadTypeRegistry.serverboundPlay().register(type, codec);
   }

   @Override
   public boolean canSend(CustomPacketPayload.Type<?> type) {
      return ClientPlayNetworking.canSend(type);
   }

   @Override
   public void send(CustomPacketPayload payload) {
      ClientPlayNetworking.send(payload);
   }
}
