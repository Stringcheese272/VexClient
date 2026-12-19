package org.vexclient.impl.features;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Tracks clicks per second, hit combos and attack reach for the CPS, Combo and Reach HUDs. */
public final class CombatTracker {
   private static final long CPS_WINDOW_MS = 1000L;
   private static final long COMBO_TIMEOUT_MS = 2000L;
   private static final long REACH_TIMEOUT_MS = 3000L;
   private static final Deque<Long> LEFT = new ArrayDeque<>();
   private static final Deque<Long> RIGHT = new ArrayDeque<>();
   private static int combo = 0;
   private static long lastHit = 0L;
   private static int lastHurtTime = 0;
   private static double lastReach = -1.0;
   private static long lastReachTime = 0L;
   /** Who you hit last (PvP Info), kept weakly so a removed entity isn't held on to. */
   private static java.lang.ref.WeakReference<LivingEntity> lastTarget = new java.lang.ref.WeakReference<>(null);
   private static long lastTargetTime = 0L;

   private CombatTracker() {
   }

   /** When each mouse button was last pressed (System.nanoTime), so a quick click can still be shown. */
   private static volatile long lastLeftClick = 0L;
   private static volatile long lastRightClick = 0L;

   /** Mouse button pressed (0 = left, 1 = right) while no screen is open. */
   public static synchronized void onClick(int button) {
      long now = System.currentTimeMillis();
      if (button == 0) {
         LEFT.addLast(now);
         lastLeftClick = System.nanoTime();
      } else if (button == 1) {
         RIGHT.addLast(now);
         lastRightClick = System.nanoTime();
      }
   }

   /** Whether this mouse button (0 = left, 1 = right) was pressed within the last {@code nanos}. */
   public static boolean clickedWithin(int button, long nanos) {
      long last = button == 0 ? lastLeftClick : lastRightClick;
      return last != 0L && System.nanoTime() - last < nanos;
   }

   public static synchronized int leftCps() {
      return count(LEFT);
   }

   public static synchronized int rightCps() {
      return count(RIGHT);
   }

   private static int count(Deque<Long> clicks) {
      long cutoff = System.currentTimeMillis() - CPS_WINDOW_MS;
      while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) {
         clicks.removeFirst();
      }
      return clicks.size();
   }

   /** The local player attacked an entity. */
   public static void onAttack(Entity target) {
      org.vexclient.impl.features.ragdoll.Ragdolls.noteAttack(target);
      org.vexclient.mod.mods.ParticlesMod.onHit(target);
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || !(target instanceof LivingEntity)) {
         return;
      }

      long now = System.currentTimeMillis();
      combo = now - lastHit > COMBO_TIMEOUT_MS ? 1 : combo + 1;
      lastHit = now;

      // Reach: from the eyes to where the crosshair hit the target, or the nearest point of its hitbox.
      Vec3 eyes = player.getEyePosition();
      HitResult hit = mc.hitResult;
      Vec3 point = hit instanceof EntityHitResult entityHit && entityHit.getEntity() == target
         ? hit.getLocation()
         : target.getBoundingBox().getCenter();
      lastReach = eyes.distanceTo(point);
      lastReachTime = now;
      lastTarget = new java.lang.ref.WeakReference<>((LivingEntity)target);
      lastTargetTime = now;
   }

   /** Called every client tick: getting hit ends the combo. */
   public static void tick() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         combo = 0;
         lastHurtTime = 0;
         return;
      }
      if (player.hurtTime > lastHurtTime) {
         combo = 0;
      }
      lastHurtTime = player.hurtTime;
   }

   /** Who you last hit within the last few seconds, if they're still alive and in the world; else null. */
   public static LivingEntity target(long timeoutMs) {
      LivingEntity target = lastTarget.get();
      if (target == null || target.isRemoved() || !target.isAlive() || System.currentTimeMillis() - lastTargetTime > timeoutMs) {
         return null;
      }
      return target;
   }

   public static int combo() {
      return System.currentTimeMillis() - lastHit > COMBO_TIMEOUT_MS ? 0 : combo;
   }

   /** Last attack distance in blocks, or -1 if there was no recent attack. */
   public static double reach() {
      return lastReach >= 0 && System.currentTimeMillis() - lastReachTime <= REACH_TIMEOUT_MS ? lastReach : -1.0;
   }
}
