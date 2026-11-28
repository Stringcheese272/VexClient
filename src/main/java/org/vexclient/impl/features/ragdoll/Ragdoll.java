package org.vexclient.impl.features.ragdoll;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One dead entity as a physics ragdoll. Every part of its model (head, body, arms, legs...) becomes
 * a solid box that falls, tumbles and lands on blocks. Limbs are pinned to the torso at their
 * joints, or fly off on their own when limbs fall off.
 *
 * <p>Each box is simulated as its 8 corners (Verlet integration), kept rigid by shape matching.
 * Joints pin the same point of two boxes together. Corners collide with block collision shapes.
 * All positions are in blocks, relative to where the entity died.
 */
public final class Ragdoll {
   private static final int SUBSTEPS = 4;
   private static final int ITERATIONS = 3;
   /** Blocks per tick², a bit lighter than Minecraft's so the fall is easy to watch. */
   private static final float GRAVITY = 0.06F;
   private static final float GRAVITY_STEP = GRAVITY / (SUBSTEPS * SUBSTEPS);
   private static final float AIR_DRAG = 0.996F;
   private static final float LIQUID_DRAG = 0.9F;
   /** How much of a walker's speed goes into what they walk through. */
   private static final float KICK = 0.6F;
   /** How much of the overlap with a walker is undone each step. */
   private static final float PUSH = 0.5F;
   /** How much sliding along a block a touching corner loses each step. */
   private static final float FRICTION = 0.45F;
   private static final float MODEL_LIFT = 1.501F;

   public final LivingEntity entity;
   final Level level;
   private final Random random;
   private final float yaw;
   final double anchorX, anchorY, anchorZ;
   private final Vector3f startVelocity;
   private final Vector3f startSpin;
   private final boolean detach;
   int age;

   /** Model units to blocks from the anchor, as Minecraft draws this entity. Set on its first frame. */
   private Matrix4f modelMatrix;
   private boolean built;
   /** A part wrapping the whole model (like "root"), held still while its children are simulated. */
   private String wrapperName;
   private PartPose wrapperPose;
   private final List<Body> bodies = new ArrayList<>();
   private final List<Joint> joints = new ArrayList<>();
   private Body torso;
   private int stillTicks;
   private boolean asleep;

   Ragdoll(LivingEntity entity, Vector3f velocity, Vector3f spin, boolean detach) {
      this.entity = entity;
      this.level = entity.level();
      this.random = new Random(entity.getId() * 31L + entity.tickCount);
      this.yaw = entity.yBodyRot;
      this.anchorX = entity.getX();
      this.anchorY = entity.getY();
      this.anchorZ = entity.getZ();
      this.startVelocity = velocity;
      this.startSpin = spin;
      this.detach = detach;
   }

   float yaw() {
      return this.yaw;
   }

   boolean hasModelMatrix() {
      return this.modelMatrix != null;
   }

   /**
    * How Minecraft places this entity's model: its scale, the turn we apply, the flip, the
    * renderer's own scale and the lift, down to pixels.
    */
   void setModelMatrix(float scale, Matrix4f rendererScale) {
      this.modelMatrix = new Matrix4f()
         .scale(scale)
         .rotateY((float)Math.toRadians(180.0F - this.yaw))
         .scale(-1.0F, -1.0F, 1.0F)
         .mul(rendererScale)
         .translate(0.0F, -MODEL_LIFT, 0.0F)
         .scale(1.0F / 16.0F);
   }

   // ---------- Building from the model ----------

   /** Builds the boxes from the model the first time it's drawn, in the pose it was drawn in. */
   void build(Map<String, ModelPart> rootParts) {
      if (this.built || this.modelMatrix == null) {
         return;
      }
      this.built = true;
      Map<String, ModelPart> parts = rootParts;
      Matrix4f parent = new Matrix4f();
      if (parts.size() == 1) {
         Map.Entry<String, ModelPart> only = parts.entrySet().iterator().next();
         ModelPart wrapper = only.getValue();
         Map<String, ModelPart> inner = children(wrapper);
         if (!inner.isEmpty()) {
            this.wrapperName = only.getKey();
            this.wrapperPose = wrapper.storePose();
            parent = local(wrapper);
            parts = inner;
         }
      }
      Matrix4f toWorld = new Matrix4f(this.modelMatrix).mul(parent);
      for (Map.Entry<String, ModelPart> entry : parts.entrySet()) {
         ModelPart part = entry.getValue();
         if (!part.visible) {
            continue;
         }
         float[] box = bounds(part);
         if (box != null) {
            this.bodies.add(new Body(entry.getKey(), part, toWorld, box));
         }
      }
      if (this.bodies.isEmpty()) {
         return;
      }
      for (Body body : this.bodies) {
         if (this.torso == null || body.volume > this.torso.volume) {
            this.torso = body;
         }
      }
      if (!this.detach) {
         for (Body body : this.bodies) {
            if (body != this.torso) {
               // Pinned to the torso where the part pivots (shoulder, hip, neck).
               Vector3f pivot = new Matrix4f(toWorld).mul(body.rest).transformPosition(new Vector3f());
               this.joints.add(new Joint(this.torso, body, pivot));
            }
         }
      }
      this.launch();
   }

   /** Gives every corner its starting motion: the knock, a topple, and for loose limbs a burst outward. */
   private void launch() {
      Vector3f center = new Vector3f();
      float mass = 0.0F;
      for (Body body : this.bodies) {
         center.fma(body.mass, body.center0);
         mass += body.mass;
      }
      center.div(mass);
      for (Body body : this.bodies) {
         Vector3f velocity = new Vector3f(this.startVelocity);
         Vector3f spin = new Vector3f(this.startSpin);
         if (this.detach) {
            Vector3f out = new Vector3f(body.center0).sub(center);
            out.y = 0.0F;
            if (out.lengthSquared() < 1.0E-4F) {
               float angle = this.random.nextFloat() * (float)Math.PI * 2.0F;
               out.set(Math.cos(angle), 0.0F, Math.sin(angle));
            }
            out.normalize(0.08F + this.random.nextFloat() * 0.12F);
            velocity.add(out).add(0.0F, 0.1F + this.random.nextFloat() * 0.15F, 0.0F);
            spin.add((this.random.nextFloat() - 0.5F) * 0.6F, (this.random.nextFloat() - 0.5F) * 0.6F, (this.random.nextFloat() - 0.5F) * 0.6F);
         }
         if (!this.detach && body != this.torso) {
            // Joints go slack: each limb starts swinging a little on its own, so legs buckle.
            spin.add((this.random.nextFloat() - 0.5F) * 0.3F, 0.0F, (this.random.nextFloat() - 0.5F) * 0.3F);
         }
         Vector3f around = this.detach || body != this.torso ? body.center0 : center;
         for (int i = 0; i < 8; ++i) {
            Vector3f move = new Vector3f(spin).cross(new Vector3f(body.p[i]).sub(around)).add(velocity).div(SUBSTEPS);
            body.old[i].set(body.p[i]).sub(move);
         }
      }
   }

   private static Map<String, ModelPart> children(ModelPart part) {
      return ((ModelPartChildren)(Object)part).vex$children();
   }

   /** A part's own transform within its parent, in pixels, as ModelPart applies it. */
   private static Matrix4f local(ModelPart part) {
      return new Matrix4f().translate(part.x, part.y, part.z).rotate(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)).scale(part.xScale, part.yScale, part.zScale);
   }

   /** The box around a part's cubes (or its children's), in the part's own pixels: min x,y,z then max x,y,z. */
   private static float[] bounds(ModelPart part) {
      float[] box = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
      boolean any = false;
      for (ModelPart.Cube cube : ((ModelPartChildren)(Object)part).vex$cubes()) {
         grow(box, cube.minX, cube.minY, cube.minZ);
         grow(box, cube.maxX, cube.maxY, cube.maxZ);
         any = true;
      }
      if (!any) {
         for (ModelPart child : children(part).values()) {
            Matrix4f childLocal = local(child);
            for (ModelPart.Cube cube : ((ModelPartChildren)(Object)child).vex$cubes()) {
               for (int i = 0; i < 8; ++i) {
                  Vector3f corner = childLocal.transformPosition(new Vector3f((i & 1) == 0 ? cube.minX : cube.maxX, (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ));
                  grow(box, corner.x, corner.y, corner.z);
                  any = true;
               }
            }
         }
      }
      if (!any) {
         return null;
      }
      // Very thin parts (wings, ears) still need some thickness to roll over.
      for (int axis = 0; axis < 3; ++axis) {
         if (box[axis + 3] - box[axis] < 1.0F) {
            float middle = (box[axis] + box[axis + 3]) / 2.0F;
            box[axis] = middle - 0.5F;
            box[axis + 3] = middle + 0.5F;
         }
      }
      return box;
   }

   private static void grow(float[] box, float x, float y, float z) {
      box[0] = Math.min(box[0], x);
      box[1] = Math.min(box[1], y);
      box[2] = Math.min(box[2], z);
      box[3] = Math.max(box[3], x);
      box[4] = Math.max(box[4], y);
      box[5] = Math.max(box[5], z);
   }

   // ---------- Physics (20 times a second) ----------

   void tick() {
      ++this.age;
      for (Body body : this.bodies) {
         body.tickC.set(body.c);
         body.tickQ.set(body.q);
      }
      if (!this.built || this.bodies.isEmpty()) {
         return;
      }
      this.findPushers();
      if (!this.pushers.isEmpty()) {
         this.asleep = false;
         this.stillTicks = 0;
      }
      if (this.asleep) {
         return;
      }
      for (Body body : this.bodies) {
         BlockPos at = BlockPos.containing(this.anchorX + body.c.x, this.anchorY + body.c.y, this.anchorZ + body.c.z);
         body.inLiquid = !this.level.getFluidState(at).isEmpty();
      }
      for (int step = 0; step < SUBSTEPS; ++step) {
         for (Body body : this.bodies) {
            body.integrate();
            this.push(body);
         }
         for (int iteration = 0; iteration < ITERATIONS; ++iteration) {
            for (Joint joint : this.joints) {
               joint.solve();
            }
            for (Body body : this.bodies) {
               body.match();
            }
            for (Body body : this.bodies) {
               for (int i = 0; i < 8; ++i) {
                  this.collide(body.p[i], body.old[i]);
               }
            }
         }
         for (Body body : this.bodies) {
            body.match();
         }
      }
      // Settled: stop simulating once nothing has moved for a while.
      float moved = 0.0F;
      for (Body body : this.bodies) {
         moved = Math.max(moved, body.c.distance(body.tickC));
         moved = Math.max(moved, Math.abs(body.q.dot(body.tickQ)) < 0.99999F ? 1.0F : 0.0F);
      }
      this.stillTicks = moved < 0.002F ? this.stillTicks + 1 : 0;
      if (this.stillTicks > 10 && this.age > 20) {
         this.asleep = true;
      }
   }

   /** Players and mobs touching the ragdoll this tick: their box (from the anchor) and how they moved. */
   private final List<float[]> pushers = new ArrayList<>();

   private void findPushers() {
      this.pushers.clear();
      float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
      for (Body body : this.bodies) {
         minX = Math.min(minX, body.c.x); minY = Math.min(minY, body.c.y); minZ = Math.min(minZ, body.c.z);
         maxX = Math.max(maxX, body.c.x); maxY = Math.max(maxY, body.c.y); maxZ = Math.max(maxZ, body.c.z);
      }
      AABB area = new AABB(this.anchorX + minX, this.anchorY + minY, this.anchorZ + minZ, this.anchorX + maxX, this.anchorY + maxY, this.anchorZ + maxZ).inflate(1.5);
      for (net.minecraft.world.entity.Entity other : this.level.getEntities((net.minecraft.world.entity.Entity)null, area, (e) -> e instanceof LivingEntity living && living != this.entity && living.isAlive() && !living.isSpectator())) {
         AABB box = other.getBoundingBox();
         this.pushers.add(new float[]{
            (float)(box.minX - this.anchorX), (float)(box.minY - this.anchorY), (float)(box.minZ - this.anchorZ),
            (float)(box.maxX - this.anchorX), (float)(box.maxY - this.anchorY), (float)(box.maxZ - this.anchorZ),
            (float)(other.getX() - other.xo), (float)(other.getZ() - other.zo)});
      }
   }

   /** Shoves a box out of anyone walking into it, carrying it along with their movement. */
   private void push(Body body) {
      if (this.pushers.isEmpty()) {
         return;
      }
      float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
      for (Vector3f p : body.p) {
         minX = Math.min(minX, p.x); minY = Math.min(minY, p.y); minZ = Math.min(minZ, p.z);
         maxX = Math.max(maxX, p.x); maxY = Math.max(maxY, p.y); maxZ = Math.max(maxZ, p.z);
      }
      for (float[] box : this.pushers) {
         if (maxX <= box[0] || minX >= box[3] || maxY <= box[1] || minY >= box[4] || maxZ <= box[2] || minZ >= box[5]) {
            continue;
         }
         // Out sideways, away from them, by the shorter way.
         float centerX = (box[0] + box[3]) / 2.0F, centerZ = (box[2] + box[5]) / 2.0F;
         float outX = (minX + maxX) / 2.0F < centerX ? box[0] - maxX : box[3] - minX;
         float outZ = (minZ + maxZ) / 2.0F < centerZ ? box[2] - maxZ : box[5] - minZ;
         float moveX = 0.0F, moveZ = 0.0F;
         if (Math.abs(outX) < Math.abs(outZ)) {
            moveX = outX * PUSH;
         } else {
            moveZ = outZ * PUSH;
         }
         // Kicked along with how they're walking, a little up, and spun from where it was hit.
         float speed = (float)Math.sqrt(box[6] * box[6] + box[7] * box[7]);
         float kickX = box[6] * KICK / SUBSTEPS, kickZ = box[7] * KICK / SUBSTEPS, kickY = speed * 0.3F / SUBSTEPS;
         float lowest = minY;
         for (int i = 0; i < 8; ++i) {
            Vector3f p = body.p[i];
            // Corners lower down get more of the kick, so things trip and roll instead of sliding.
            float low = 1.5F - Math.min(1.0F, (p.y - lowest) / Math.max(0.1F, maxY - lowest));
            p.x += moveX;
            p.z += moveZ;
            body.old[i].x -= kickX * low;
            body.old[i].z -= kickZ * low;
            body.old[i].y -= kickY;
         }
      }
   }

   /** Pushes a corner out of any block it went into, and drags it along the surface. */
   private void collide(Vector3f p, Vector3f old) {
      double wx = this.anchorX + p.x;
      double wy = this.anchorY + p.y;
      double wz = this.anchorZ + p.z;
      BlockPos pos = BlockPos.containing(wx, wy, wz);
      VoxelShape shape = this.level.getBlockState(pos).getCollisionShape(this.level, pos);
      if (shape.isEmpty()) {
         return;
      }
      for (AABB box : shape.toAabbs()) {
         double minX = pos.getX() + box.minX, maxX = pos.getX() + box.maxX;
         double minY = pos.getY() + box.minY, maxY = pos.getY() + box.maxY;
         double minZ = pos.getZ() + box.minZ, maxZ = pos.getZ() + box.maxZ;
         if (wx <= minX || wx >= maxX || wy <= minY || wy >= maxY || wz <= minZ || wz >= maxZ) {
            continue;
         }
         // Out through the face it most likely came in by: the top if it came from above, else the nearest.
         double[] depth = {wx - minX, maxX - wx, wy - minY, maxY - wy, wz - minZ, maxZ - wz};
         int face = 3;
         if (this.anchorY + old.y < maxY - 1.0E-3) {
            for (int i = 0; i < 6; ++i) {
               if (depth[i] < depth[face]) {
                  face = i;
               }
            }
         }
         int axis = face / 2;
         float push = (float)((face % 2 == 0 ? -depth[face] : depth[face]) + (face % 2 == 0 ? -1.0E-4 : 1.0E-4));
         if (axis == 0) {
            p.x += push;
            old.x = p.x;
            old.y += (p.y - old.y) * FRICTION;
            old.z += (p.z - old.z) * FRICTION;
         } else if (axis == 1) {
            p.y += push;
            old.y = p.y;
            old.x += (p.x - old.x) * FRICTION;
            old.z += (p.z - old.z) * FRICTION;
         } else {
            p.z += push;
            old.z = p.z;
            old.x += (p.x - old.x) * FRICTION;
            old.y += (p.y - old.y) * FRICTION;
         }
         return;
      }
   }

   // ---------- Drawing ----------

   /** Puts each simulated part of a model where its box is now. Parts the ragdoll doesn't know stay as they are. */
   void pose(Map<String, ModelPart> rootParts, float partial) {
      if (!this.built || this.bodies.isEmpty()) {
         return;
      }
      Map<String, ModelPart> parts = rootParts;
      if (this.wrapperName != null) {
         ModelPart wrapper = rootParts.get(this.wrapperName);
         if (wrapper == null) {
            return;
         }
         wrapper.loadPose(this.wrapperPose);
         parts = children(wrapper);
      }
      Vector3f c = new Vector3f();
      Quaternionf q = new Quaternionf();
      Quaternionf rotation = new Quaternionf();
      Vector3f euler = new Vector3f();
      Vector3f translation = new Vector3f();
      for (Body body : this.bodies) {
         ModelPart part = parts.get(body.name);
         if (part == null) {
            continue;
         }
         body.tickC.lerp(body.c, partial, c);
         body.tickQ.slerp(body.q, partial, q);
         // How the box moved since it was built, brought back into the model's own pixels.
         Matrix4f moved = new Matrix4f().translate(c).rotate(q).translate(-body.center0.x, -body.center0.y, -body.center0.z);
         Matrix4f local = new Matrix4f(body.toModel).mul(moved).mul(body.toWorld).mul(body.rest);
         local.getTranslation(translation);
         local.getNormalizedRotation(rotation).getEulerAnglesZYX(euler);
         part.x = translation.x;
         part.y = translation.y;
         part.z = translation.z;
         part.xRot = euler.x;
         part.yRot = euler.y;
         part.zRot = euler.z;
      }
   }

   /** Where the ragdoll is now (its torso), in blocks from the anchor. */
   Vector3f center() {
      return this.torso == null ? new Vector3f() : this.torso.c;
   }

   /** One model part as a solid box: its 8 corners, kept in shape. */
   private static final class Body {
      final String name;
      /** The part's own transform within its parent when built (pixels). */
      final Matrix4f rest;
      /** Parent's pixels to blocks from the anchor, and back. */
      final Matrix4f toWorld;
      final Matrix4f toModel;
      final float[] box;
      final Vector3f center0 = new Vector3f();
      /** Corner offsets from the center when built. */
      final Vector3f[] restOffsets = new Vector3f[8];
      final Vector3f[] p = new Vector3f[8];
      final Vector3f[] old = new Vector3f[8];
      final Vector3f c = new Vector3f();
      final Quaternionf q = new Quaternionf();
      final Vector3f tickC = new Vector3f();
      final Quaternionf tickQ = new Quaternionf();
      final float volume;
      final float mass;
      final float invMass;
      boolean inLiquid;
      /** From blocks (anchor) to the part's pixels, for finding points inside the box. */
      final Matrix4f worldToPart;

      Body(String name, ModelPart part, Matrix4f toWorld, float[] box) {
         this.name = name;
         this.rest = local(part);
         this.toWorld = new Matrix4f(toWorld);
         this.toModel = new Matrix4f(toWorld).invert();
         this.box = box;
         Matrix4f partToWorld = new Matrix4f(toWorld).mul(this.rest);
         this.worldToPart = new Matrix4f(partToWorld).invert();
         for (int i = 0; i < 8; ++i) {
            this.p[i] = partToWorld.transformPosition(new Vector3f((i & 1) == 0 ? box[0] : box[3], (i & 2) == 0 ? box[1] : box[4], (i & 4) == 0 ? box[2] : box[5]));
            this.center0.add(this.p[i]);
         }
         this.center0.div(8.0F);
         for (int i = 0; i < 8; ++i) {
            this.restOffsets[i] = new Vector3f(this.p[i]).sub(this.center0);
            this.old[i] = new Vector3f(this.p[i]);
         }
         this.c.set(this.center0);
         this.tickC.set(this.center0);
         float sx = this.p[1].distance(this.p[0]);
         float sy = this.p[2].distance(this.p[0]);
         float sz = this.p[4].distance(this.p[0]);
         this.volume = sx * sy * sz;
         this.mass = Math.max(0.002F, this.volume);
         this.invMass = 1.0F / this.mass;
      }

      void integrate() {
         // In water or lava: thick drag and slow sinking.
         float drag = this.inLiquid ? LIQUID_DRAG : AIR_DRAG;
         float gravity = this.inLiquid ? GRAVITY_STEP * 0.2F : GRAVITY_STEP;
         for (int i = 0; i < 8; ++i) {
            Vector3f p = this.p[i];
            Vector3f old = this.old[i];
            float vx = (p.x - old.x) * drag;
            float vy = (p.y - old.y) * drag - gravity;
            float vz = (p.z - old.z) * drag;
            old.set(p);
            p.add(vx, vy, vz);
         }
      }

      /** Snaps the corners back into the box's shape, as close as possible to where they are (shape matching). */
      void match() {
         this.c.zero();
         for (int i = 0; i < 8; ++i) {
            this.c.add(this.p[i]);
         }
         this.c.div(8.0F);
         // A = sum of (p - c) * restOffset^T
         Matrix3f a = new Matrix3f().zero();
         Vector3f d = new Vector3f();
         for (int i = 0; i < 8; ++i) {
            this.p[i].sub(this.c, d);
            Vector3f r = this.restOffsets[i];
            a.m00 += d.x * r.x; a.m10 += d.x * r.y; a.m20 += d.x * r.z;
            a.m01 += d.y * r.x; a.m11 += d.y * r.y; a.m21 += d.y * r.z;
            a.m02 += d.z * r.x; a.m12 += d.z * r.y; a.m22 += d.z * r.z;
         }
         extractRotation(a, this.q);
         for (int i = 0; i < 8; ++i) {
            this.q.transform(this.restOffsets[i], this.p[i]).add(this.c);
         }
      }

      /** Rotation part of a matrix, refined from the last one (Müller et al., 2016). */
      private static void extractRotation(Matrix3f a, Quaternionf q) {
         Matrix3f r = new Matrix3f();
         Vector3f r0 = new Vector3f(), r1 = new Vector3f(), r2 = new Vector3f();
         Vector3f a0 = new Vector3f(), a1 = new Vector3f(), a2 = new Vector3f();
         a.getColumn(0, a0);
         a.getColumn(1, a1);
         a.getColumn(2, a2);
         for (int i = 0; i < 6; ++i) {
            q.get(r);
            r.getColumn(0, r0);
            r.getColumn(1, r1);
            r.getColumn(2, r2);
            Vector3f omega = new Vector3f(r0).cross(a0).add(new Vector3f(r1).cross(a1)).add(new Vector3f(r2).cross(a2));
            omega.div(Math.abs(r0.dot(a0) + r1.dot(a1) + r2.dot(a2)) + 1.0E-9F);
            float w = omega.length();
            if (w < 1.0E-9F) {
               break;
            }
            new Quaternionf().rotationAxis(w, omega.x / w, omega.y / w, omega.z / w).mul(q, q);
            q.normalize();
         }
      }

      /** How much each corner counts toward a point fixed in this box (trilinear weights). */
      float[] weights(Vector3f worldPoint) {
         Vector3f local = this.worldToPart.transformPosition(new Vector3f(worldPoint));
         float u = (local.x - this.box[0]) / (this.box[3] - this.box[0]);
         float v = (local.y - this.box[1]) / (this.box[4] - this.box[1]);
         float w = (local.z - this.box[2]) / (this.box[5] - this.box[2]);
         float[] weights = new float[8];
         for (int i = 0; i < 8; ++i) {
            weights[i] = ((i & 1) == 0 ? 1.0F - u : u) * ((i & 2) == 0 ? 1.0F - v : v) * ((i & 4) == 0 ? 1.0F - w : w);
         }
         return weights;
      }

      Vector3f point(float[] weights, Vector3f out) {
         out.zero();
         for (int i = 0; i < 8; ++i) {
            out.fma(weights[i], this.p[i]);
         }
         return out;
      }
   }

   /** Two boxes pinned together at one point, like a shoulder or hip. */
   private static final class Joint {
      final Body a, b;
      final float[] wa, wb;
      final float denominator;
      /** Limbs keep at least this far from the torso's center, so they don't fold into it. */
      final float minDistance;

      Joint(Body a, Body b, Vector3f pivot) {
         this.a = a;
         this.b = b;
         this.wa = a.weights(pivot);
         this.wb = b.weights(pivot);
         float sa = 0.0F, sb = 0.0F;
         for (int i = 0; i < 8; ++i) {
            sa += this.wa[i] * this.wa[i];
            sb += this.wb[i] * this.wb[i];
         }
         this.denominator = a.invMass * sa + b.invMass * sb;
         this.minDistance = a.center0.distance(b.center0) * 0.75F;
      }

      void solve() {
         Vector3f pa = this.a.point(this.wa, new Vector3f());
         Vector3f pb = this.b.point(this.wb, new Vector3f());
         Vector3f d = pb.sub(pa).div(this.denominator);
         for (int i = 0; i < 8; ++i) {
            this.a.p[i].fma(this.wa[i] * this.a.invMass, d);
            this.b.p[i].fma(-this.wb[i] * this.b.invMass, d);
         }
         // Keep the limb from passing through the torso.
         Vector3f ca = average(this.a.p), cb = average(this.b.p);
         Vector3f apart = cb.sub(ca);
         float distance = apart.length();
         if (distance < this.minDistance && distance > 1.0E-5F) {
            apart.mul((this.minDistance - distance) / distance / (this.a.invMass + this.b.invMass));
            for (int i = 0; i < 8; ++i) {
               this.a.p[i].fma(-this.a.invMass, apart);
               this.b.p[i].fma(this.b.invMass, apart);
            }
         }
      }

      private static Vector3f average(Vector3f[] points) {
         Vector3f out = new Vector3f();
         for (Vector3f point : points) {
            out.add(point);
         }
         return out.div(points.length);
      }
   }
}
