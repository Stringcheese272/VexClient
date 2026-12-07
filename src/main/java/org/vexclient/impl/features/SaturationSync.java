package org.vexclient.impl.features;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.vexclient.impl.features.mixins.render.DebugEntriesInvoker;
import org.vexclient.mod.mods.SaturationMod;

/**
 * Saturation: takes exhaustion, saturation and natural regeneration from servers running AppleSkin,
 * using AppleSkin's own channels, and adds the F3 food stats line.
 */
public final class SaturationSync {
   public record Exhaustion(float value) implements CustomPacketPayload {
      public static final Type<Exhaustion> TYPE = new Type<>(Identifier.fromNamespaceAndPath("appleskin", "exhaustion"));
      public static final StreamCodec<FriendlyByteBuf, Exhaustion> CODEC = StreamCodec.of((buf, p) -> buf.writeFloat(p.value()), buf -> new Exhaustion(buf.readFloat()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Saturation(float value) implements CustomPacketPayload {
      public static final Type<Saturation> TYPE = new Type<>(Identifier.fromNamespaceAndPath("appleskin", "saturation"));
      public static final StreamCodec<FriendlyByteBuf, Saturation> CODEC = StreamCodec.of((buf, p) -> buf.writeFloat(p.value()), buf -> new Saturation(buf.readFloat()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Regeneration(boolean value) implements CustomPacketPayload {
      public static final Type<Regeneration> TYPE = new Type<>(Identifier.fromNamespaceAndPath("appleskin", "natural_regeneration"));
      public static final StreamCodec<FriendlyByteBuf, Regeneration> CODEC = StreamCodec.of((buf, p) -> buf.writeBoolean(p.value()), buf -> new Regeneration(buf.readBoolean()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   private SaturationSync() {
   }

   /** Call once while the mod loads. */
   public static void init() {
      DebugEntriesInvoker.vex$register(Identifier.fromNamespaceAndPath("vexclient", "food_stats"), new DebugScreenEntry() {
         public void display(DebugScreenDisplayer lines, Level level, LevelChunk clientChunk, LevelChunk chunk) {
            if (level != null) {
               String line = SaturationMod.debugLine(Minecraft.getInstance().player);
               if (line != null) {
                  lines.addToGroup(Identifier.fromNamespaceAndPath("vexclient", "food_stats"), line);
               }
            }
         }
      });
      // With AppleSkin installed too, it registers these channels itself, and twice would crash.
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("appleskin")) {
         return;
      }
      PayloadTypeRegistry.clientboundPlay().register(Exhaustion.TYPE, Exhaustion.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(Saturation.TYPE, Saturation.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(Regeneration.TYPE, Regeneration.CODEC);
      ClientPlayNetworking.registerGlobalReceiver(Exhaustion.TYPE, (payload, context) -> context.client().execute(() -> {
         if (context.client().player != null) {
            SaturationMod.setExhaustion(context.client().player, payload.value());
         }
      }));
      ClientPlayNetworking.registerGlobalReceiver(Saturation.TYPE, (payload, context) -> context.client().execute(() -> {
         if (context.client().player != null) {
            context.client().player.getFoodData().setSaturation(payload.value());
         }
      }));
      ClientPlayNetworking.registerGlobalReceiver(Regeneration.TYPE, (payload, context) -> SaturationMod.naturalRegeneration = payload.value());
   }
}
