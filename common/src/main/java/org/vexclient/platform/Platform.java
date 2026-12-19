package org.vexclient.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * What VexClient needs from the mod loader. The shared code only talks to this; each loader folder
 * (fabric/, neoforge/, forge/) has one implementation, found by name when it's first used.
 */
public interface Platform {
   /** "fabric", "neoforge" or "forge" (Quilt runs the Fabric build and reports "fabric"). */
   String loader();

   /** The game folder (.minecraft or the instance folder). */
   Path gameDir();

   /** The config folder inside the game folder. */
   Path configDir();

   boolean isModLoaded(String id);

   /** A mod's version, or "" when it isn't loaded. */
   String modVersion(String id);

   /** Adds a key binding to the Controls screen and returns it. */
   KeyMapping registerKey(KeyMapping key);

   /** Runs every client tick, at its start or end. */
   void onClientTick(boolean start, Consumer<Minecraft> run);

   /** Runs once while the game is closing. */
   void onClientStopping(Runnable run);

   /** Lets VexClient add lines to item tooltips. */
   void onItemTooltip(TooltipHook hook);

   /** Runs when the player leaves a server or world. */
   void onDisconnect(Runnable run);

   /** A packet the server may send; the handler runs on the game thread. Optional: servers that don't know it are fine. */
   <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler);

   /** A packet VexClient may send to a server that asked for it. */
   <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

   /** Whether the connected server accepts this packet. */
   boolean canSend(CustomPacketPayload.Type<?> type);

   void send(CustomPacketPayload payload);

   interface TooltipHook {
      void add(ItemStack stack, TooltipFlag flag, List<Component> lines);
   }

   /** The loader's implementation. */
   static Platform get() {
      return Holder.INSTANCE;
   }

   final class Holder {
      private static final String[] IMPLEMENTATIONS = {
         "org.vexclient.platform.fabric.FabricPlatform",
         "org.vexclient.platform.neoforge.NeoForgePlatform",
         "org.vexclient.platform.forge.ForgePlatform"
      };
      static final Platform INSTANCE = find();

      private static Platform find() {
         for (String name : IMPLEMENTATIONS) {
            try {
               return (Platform) Class.forName(name, true, Platform.class.getClassLoader()).getDeclaredConstructor().newInstance();
            } catch (ClassNotFoundException e) {
               // not this loader's build
            } catch (ReflectiveOperationException e) {
               throw new IllegalStateException("Couldn't start VexClient's " + name, e);
            }
         }
         throw new IllegalStateException("This VexClient build has no mod loader support");
      }

      private Holder() {
      }
   }
}
