package org.vexclient.impl.features;

import com.google.common.collect.Iterables;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.vexclient.mod.mods.CrystalOptimizerMod;

/**
 * Crystal Optimizer, after Marlow's Crystal Optimizer (MIT, Bram and Marlow). When you hit an end
 * crystal hard enough to break it, it is hidden on your screen right away instead of when the
 * server's removal arrives, and clicks aim past it at whatever is behind. It is only hidden for 30
 * ticks, or until the server answers a later block action, so a crystal that didn't really break
 * comes back. Hits and placements still go to the server exactly as normal.
 *
 * <p>Servers that don't want it can send {@code marlowcrystal:opt_out} (the same channel as the
 * original mod); it then stays off until you leave the server.
 */
public final class CrystalOptimizer {
   private static final int HIDDEN_TICKS = 30;
   /** Strength that ends this soon may be gone by the time the server sees the hit. */
   private static final int STRENGTH_ENDING_TICKS = 30;

   /** Crystals broken on this side: tick broken at, and the block sequence at the time. */
   private static final Map<Entity, int[]> kept = new WeakHashMap<>();
   private static int ticks;
   private static boolean seeingPast;
   private static volatile boolean optedOut;
   /** Marlow's Crystal Optimizer is installed too: leave crystals to it, and don't take its channel. */
   private static boolean marlowInstalled;

   // While a click is aimed past a hidden crystal: the real crosshair target and the swapped ones.
   private static HitResult crosshair;
   private static boolean attackSwapped;
   private static HitResult crystalBase;

   private CrystalOptimizer() {
   }

   /** Implemented on ClientLevel: the sequence number block predictions are on. */
   public interface SequencedLevel {
      int vex$blockSequence();
   }

   public static boolean active() {
      return CrystalOptimizerMod.isOn() && !optedOut && !marlowInstalled;
   }

   // ---------------- Server opt-out ----------------

   public record OptOut() implements CustomPacketPayload {
      public static final Type<OptOut> TYPE = new Type<>(Identifier.fromNamespaceAndPath("marlowcrystal", "opt_out"));
      public static final StreamCodec<FriendlyByteBuf, OptOut> CODEC = StreamCodec.unit(new OptOut());

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record OptOutAck() implements CustomPacketPayload {
      public static final Type<OptOutAck> TYPE = new Type<>(Identifier.fromNamespaceAndPath("marlowcrystal", "opt_out_ack"));
      public static final StreamCodec<FriendlyByteBuf, OptOutAck> CODEC = StreamCodec.unit(new OptOutAck());

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Call once while the mod loads. */
   public static void init() {
      // Both mods would register the same opt-out channel, which crashes the game on start-up.
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("marlowcrystal")) {
         marlowInstalled = true;
         return;
      }
      PayloadTypeRegistry.playS2C().register(OptOut.TYPE, OptOut.CODEC);
      PayloadTypeRegistry.playC2S().register(OptOutAck.TYPE, OptOutAck.CODEC);
      ClientPlayNetworking.registerGlobalReceiver(OptOut.TYPE, (payload, context) -> {
         optedOut = true;
         context.client().execute(() -> {
            kept.clear();
            if (ClientPlayNetworking.canSend(OptOutAck.TYPE)) {
               ClientPlayNetworking.send(new OptOutAck());
            }
         });
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         optedOut = false;
         kept.clear();
      });
   }

   // ---------------- Breaking ----------------

   /** Client tick, while in a world and not paused. */
   public static void tick() {
      ++ticks;
   }

   /** Right after the game sends a hit on this entity. */
   public static void attacked(Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      if (!active() || !(entity instanceof EndCrystal) || mc.player == null || mc.level == null) {
         return;
      }
      // The server ignores hits on entities outside the world border.
      if (!mc.level.getWorldBorder().isWithinBounds(entity.blockPosition()) || !breaksCrystal(mc.player)) {
         return;
      }
      forgetSettled();
      if (isHidden(entity)) {
         return;
      }
      kept.put(entity, new int[]{ticks, ((SequencedLevel)mc.level).vex$blockSequence()});
   }

   /** The server has answered block actions up to this sequence number. */
   public static void acknowledged(int sequence) {
      kept.values().removeIf((k) -> k[1] < sequence);
      forgetSettled();
   }

   /** Whether this hit would do damage, which is all it takes to break a crystal. */
   private static boolean breaksCrystal(Player player) {
      double damage = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
      ItemStack weapon = player.getMainHandItem();
      if (!weapon.isEmpty()) {
         double[] bonus = {0.0};
         weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.value() == Attributes.ATTACK_DAMAGE.value()) {
               bonus[0] += modifier.amount();
            }
         });
         damage += bonus[0];
      }
      MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
      if (strength != null && (strength.getDuration() < 0 || strength.getDuration() > STRENGTH_ENDING_TICKS)) {
         damage += 3.0 * (strength.getAmplifier() + 1);
      }
      MobEffectInstance weakness = player.getEffect(MobEffects.WEAKNESS);
      if (weakness != null) {
         damage -= 4.0 * (weakness.getAmplifier() + 1);
      }
      return damage > 0.0;
   }

   // ---------------- Hiding ----------------

   public static boolean isHidden(Entity entity) {
      if (kept.isEmpty() || !active()) {
         return false;
      }
      int[] k = kept.get(entity);
      return k != null && !entity.isRemoved() && ticks - k[0] < HIDDEN_TICKS;
   }

   private static void forgetSettled() {
      kept.entrySet().removeIf((e) -> e.getKey().isRemoved() || ticks - e.getValue()[0] >= HIDDEN_TICKS);
   }

   /** Entities to draw, without hidden crystals (unless Keep render is on). */
   public static Iterable<Entity> forRendering(Iterable<Entity> entities) {
      if (kept.isEmpty() || !active() || CrystalOptimizerMod.keepRender()) {
         return entities;
      }
      return Iterables.filter(entities, (e) -> !isHidden(e));
   }

   /** Entities in the way of placing a crystal, without hidden ones. */
   public static List<Entity> withoutHidden(List<Entity> entities) {
      if (kept.isEmpty() || !active() || entities.isEmpty()) {
         return entities;
      }
      List<Entity> out = new ArrayList<>(entities.size());
      for (Entity e : entities) {
         if (!isHidden(e)) {
            out.add(e);
         }
      }
      return out;
   }

   /** Entity searches skip hidden crystals while aiming past one. */
   public static Predicate<? super Entity> lookingPast(Predicate<? super Entity> predicate) {
      if (!seeingPast || kept.isEmpty()) {
         return predicate;
      }
      return (e) -> !isHidden(e) && (predicate == null || predicate.test(e));
   }

   // ---------------- Clicking past a hidden crystal ----------------

   public static void attackStarted(Minecraft mc) {
      if (!active()) {
         return;
      }
      HitResult behind = behindHidden(mc);
      if (behind instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal) {
         crosshair = mc.hitResult;
         mc.hitResult = behind;
         attackSwapped = true;
      }
   }

   public static void attackEnded(Minecraft mc) {
      if (attackSwapped) {
         mc.hitResult = crosshair;
      }
      attackSwapped = false;
      crosshair = null;
   }

   public static void useStarted(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (!active() || player == null || mc.level == null || !player.getMainHandItem().is(Items.END_CRYSTAL) && !player.getOffhandItem().is(Items.END_CRYSTAL)) {
         return;
      }
      if (behindHidden(mc) instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
         BlockPos pos = block.getBlockPos();
         BlockState state = mc.level.getBlockState(pos);
         if ((state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) && mc.level.isEmptyBlock(pos.above())) {
            crosshair = mc.hitResult;
            crystalBase = block;
         }
      }
   }

   /** Each hand is tried in turn: aim the crystal hand at the base, anything else at the real target. */
   public static void handTried(Minecraft mc, ItemStack stack) {
      if (crystalBase != null) {
         mc.hitResult = stack != null && stack.is(Items.END_CRYSTAL) ? crystalBase : crosshair;
      }
   }

   public static void useEnded(Minecraft mc) {
      if (crystalBase != null) {
         mc.hitResult = crosshair;
      }
      crystalBase = null;
      crosshair = null;
   }

   /** What the crosshair would be on without the hidden crystal it's on, or null if it isn't on one. */
   private static HitResult behindHidden(Minecraft mc) {
      if (mc.player == null || mc.level == null || mc.player.isSpectator()) {
         return null;
      }
      if (!(mc.hitResult instanceof EntityHitResult hit) || !isHidden(hit.getEntity())) {
         return null;
      }
      seeingPast = true;
      try {
         return pick(mc);
      } finally {
         seeingPast = false;
      }
   }

   private static HitResult pick(Minecraft mc) {
      // GameRenderer.pick aims from the camera and stores the result on Minecraft; put back what was there.
      HitResult before = mc.hitResult;
      Entity beforeEntity = mc.crosshairPickEntity;
      mc.gameRenderer.pick(1.0F);
      HitResult result = mc.hitResult;
      mc.hitResult = before;
      mc.crosshairPickEntity = beforeEntity;
      return result;
   }
}
