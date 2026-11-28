package org.vexclient.impl.features.ragdoll;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.vexclient.mod.mods.RagdollMod;

/**
 * Keeps track of ragdolls: starts one when an entity dies, runs their physics, and feeds them to
 * Minecraft's own entity rendering so they look exactly like the entity (skins, armor, variants).
 * The dying entity itself is hidden while its ragdoll is shown.
 */
public final class Ragdolls {
   /** How long after you hit something its death still counts as your kill. */
   private static final long MY_KILL_WINDOW_MS = 3000L;
   private static final Map<LivingEntity, Ragdoll> RAGDOLLS = new IdentityHashMap<>();
   /** Entities the local player hit recently, by UUID, with when. */
   private static final Map<UUID, Long> RECENT_HITS = new HashMap<>();
   private static Level level;
   private static long lastTickNanos;
   /** Set while extracting a ragdoll's state, so that extraction isn't hidden like the corpse's. */
   private static boolean extractingRagdoll;

   private Ragdolls() {
   }

   /** The local player attacked this entity. */
   public static void noteAttack(Entity target) {
      if (target != null) {
         RECENT_HITS.put(target.getUUID(), System.currentTimeMillis());
      }
   }

   public static void clear() {
      RAGDOLLS.clear();
      RECENT_HITS.clear();
   }

   // ---------- Ticking ----------

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != level) {
         clear();
         level = mc.level;
      }
      lastTickNanos = System.nanoTime();
      if (mc.level == null || mc.player == null) {
         return;
      }
      float maxAge = RagdollMod.durationTicks();
      RAGDOLLS.values().removeIf((ragdoll) -> {
         ragdoll.tick();
         return ragdoll.age > maxAge;
      });
      long now = System.currentTimeMillis();
      RECENT_HITS.values().removeIf((time) -> now - time > MY_KILL_WINDOW_MS);

      for (Entity entity : mc.level.entitiesForRendering()) {
         if (entity instanceof LivingEntity living && living != mc.player && living.isDeadOrDying() && living.deathTime > 0 && !RAGDOLLS.containsKey(living)) {
            start(mc.player, living);
         }
      }
   }

   private static void start(LocalPlayer player, LivingEntity entity) {
      if (!RagdollMod.ragdollsType(entity) || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity) instanceof LivingEntityRenderer<?, ?, ?>)) {
         return;
      }
      boolean mine = RECENT_HITS.containsKey(entity.getUUID());
      if (RagdollMod.onlyMyKills() && !mine) {
         return;
      }
      // Knocked away from you and toppling over when you landed the killing hit; otherwise a
      // gentle push in a random direction so it doesn't stay balanced on its feet.
      Vector3f velocity = new Vector3f((float)entity.getDeltaMovement().x, (float)Math.max(0.0, entity.getDeltaMovement().y), (float)entity.getDeltaMovement().z);
      Vector3f direction;
      float fling = RagdollMod.fling();
      if (mine) {
         direction = new Vector3f((float)(entity.getX() - player.getX()), 0.0F, (float)(entity.getZ() - player.getZ()));
         if (direction.lengthSquared() < 1.0E-6F) {
            direction.set(0.0F, 0.0F, 1.0F);
         }
         direction.normalize();
         velocity.add(direction.x * 0.3F * fling, 0.18F * fling, direction.z * 0.3F * fling);
      } else {
         float angle = (float)(Math.random() * Math.PI * 2.0);
         direction = new Vector3f((float)Math.cos(angle), 0.0F, (float)Math.sin(angle));
         velocity.add(direction.x * 0.06F, 0.05F, direction.z * 0.06F);
      }
      // Spin about the axis that tips the top of the body toward the push.
      Vector3f spin = new Vector3f(0.0F, 1.0F, 0.0F).cross(direction).mul(mine ? 0.08F + 0.06F * fling : 0.1F);
      RAGDOLLS.put(entity, new Ragdoll(entity, velocity, spin, RagdollMod.limbsFallOff()));
   }

   /** How far between ticks this frame is drawn, for smooth movement. */
   private static float framePartial = 1.0F;

   public static boolean isRagdolled(Entity entity) {
      return entity instanceof LivingEntity living && RAGDOLLS.containsKey(living);
   }

   /** Called for every entity Minecraft prepares to draw: hides corpses that have a ragdoll. */
   public static void onExtract(Entity entity, EntityRenderState state) {
      if (extractingRagdoll || state == null || !isRagdolled(entity)) {
         return;
      }
      if (state instanceof LivingEntityRenderState living) {
         living.scale = 1.0E-4F;
      }
      state.shadowRadius = 0.0F;
      state.nameTag = null;
   }

   /**
    * Render states for every ragdoll this frame, prepared by Minecraft's own code from the entity
    * (so they get its skin, armor and variant), then moved to the ragdoll and made limp.
    */
   public static List<EntityRenderState> extractAll(java.util.function.BiFunction<Entity, Float, EntityRenderState> extractor, float partialTick) {
      List<EntityRenderState> states = new ArrayList<>();
      if (RAGDOLLS.isEmpty() || !RagdollMod.active()) {
         return states;
      }
      framePartial = partialTick;
      for (Ragdoll ragdoll : RAGDOLLS.values()) {
         EntityRenderState state;
         extractingRagdoll = true;
         try {
            state = extractor.apply(ragdoll.entity, 1.0F);
         } catch (RuntimeException e) {
            continue;
         } finally {
            extractingRagdoll = false;
         }
         if (!(state instanceof LivingEntityRenderState living)) {
            continue;
         }
         // Stays where it died; the parts are moved by the physics instead.
         living.x = ragdoll.anchorX;
         living.y = ragdoll.anchorY;
         living.z = ragdoll.anchorZ;
         living.deathTime = 0.0F;
         living.hasRedOverlay = false;
         living.walkAnimationPos = 0.0F;
         living.walkAnimationSpeed = 0.0F;
         living.bodyRot = ragdoll.yaw();
         living.yRot = 0.0F;
         living.xRot = 0.0F;
         living.isUpsideDown = false;
         living.nameTag = null;
         ((RagdollHolder)living).vex$setRagdoll(ragdoll);
         states.add(living);
      }
      return states;
   }

   /** After a model is posed for a ragdoll's state, moves its parts to where the physics has them. */
   public static void pose(Model<?> model, Object state) {
      if (state instanceof RagdollHolder holder && holder.vex$getRagdoll() instanceof Ragdoll ragdoll) {
         Map<String, ModelPart> parts = ((ModelPartChildren)(Object)model.root()).vex$children();
         ragdoll.build(parts);
         ragdoll.pose(parts, framePartial);
      }
   }

   /**
    * Replaces vanilla's body turn and death tilt for ragdolls; returns whether it did. The
    * renderer's own extra scale is needed to know where its model parts end up in the world.
    */
   public static boolean rotate(LivingEntityRenderState state, PoseStack pose, java.util.function.Consumer<PoseStack> rendererScale) {
      if (state instanceof RagdollHolder holder && holder.vex$getRagdoll() instanceof Ragdoll ragdoll) {
         if (!ragdoll.hasModelMatrix()) {
            PoseStack scale = new PoseStack();
            rendererScale.accept(scale);
            ragdoll.setModelMatrix(state.scale, new org.joml.Matrix4f(scale.last().pose()));
         }
         pose.mulPose(Axis.YP.rotationDegrees(180.0F - ragdoll.yaw()));
         return true;
      }
      return false;
   }
}
