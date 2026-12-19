package org.vexclient.impl.features;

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
      if (org.vexclient.platform.Platform.get().isModLoaded("appleskin")) {
         return;
      }
      org.vexclient.platform.Platform p = org.vexclient.platform.Platform.get();
      p.registerS2C(Exhaustion.TYPE, Exhaustion.CODEC, payload -> {
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         if (mc.player != null) {
            SaturationMod.setExhaustion(mc.player, payload.value());
         }
      });
      p.registerS2C(Saturation.TYPE, Saturation.CODEC, payload -> {
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         if (mc.player != null) {
            mc.player.getFoodData().setSaturation(payload.value());
         }
      });
      p.registerS2C(Regeneration.TYPE, Regeneration.CODEC, payload -> SaturationMod.naturalRegeneration = payload.value());
   }
}
