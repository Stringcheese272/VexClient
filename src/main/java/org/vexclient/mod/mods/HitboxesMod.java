package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Replaces Minecraft's hitboxes (F3+B) with fully customizable ones. */
public class HitboxesMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   // Showing
   private static final BoolProperty alwaysShow = Property.bool(true);
   private static final SelectProperty showOn = Property.select(0, "Everything", "Only what I'm aiming at");
   private static final BoolProperty showOwn = Property.bool(false);
   private static final BoolProperty showPlayers = Property.bool(true);
   private static final BoolProperty showHostile = Property.bool(true);
   private static final BoolProperty showPassive = Property.bool(true);
   private static final BoolProperty showItems = Property.bool(true);
   private static final BoolProperty showProjectiles = Property.bool(true);
   private static final BoolProperty showOther = Property.bool(true);
   // Box
   private static final FloatProperty lineWidth = Property.floatProp(2.0F).range(1.0F, 6.0F, 0.5F);
   private static final FloatProperty padding = Property.floatProp(0.0F).range(0.0F, 0.5F, 0.01F).unit(" blocks");
   private static final BoolProperty fill = Property.bool(false);
   private static final FloatProperty fillOpacity = Property.floatProp(0.15F).range(0.0F, 1.0F, 0.05F);
   // Colors
   private static final ColorProperty playerColor = Property.color(0xFF55FFFF);
   private static final ColorProperty hostileColor = Property.color(0xFFFF5555);
   private static final ColorProperty passiveColor = Property.color(0xFF55FF55);
   private static final ColorProperty itemColor = Property.color(0xFFFFFF55);
   private static final ColorProperty projectileColor = Property.color(0xFFFFAA00);
   private static final ColorProperty otherColor = Property.color(0xFFFFFFFF);
   private static final BoolProperty highlightTarget = Property.bool(true);
   private static final ColorProperty targetColor = Property.color(0xFFFF00FF);
   // Extras
   private static final BoolProperty eyeLine = Property.bool(true);
   private static final ColorProperty eyeColor = Property.color(0xFFFF0000);
   private static final BoolProperty lookArrow = Property.bool(true);
   private static final ColorProperty lookColor = Property.color(0xFF0000FF);
   private static final FloatProperty lookLength = Property.floatProp(2.0F).range(0.5F, 6.0F, 0.5F).unit(" blocks");
   private static final BoolProperty motionArrow = Property.bool(false);
   private static final ColorProperty motionColor = Property.color(0xFFFFFF00);
   private static final BoolProperty dragonParts = Property.bool(true);

   private static String lastForceState = "";

   public HitboxesMod() {
      super((new ModSpec("Hitboxes", "hitboxes")).description("Customize everything about hitboxes").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"),
         alwaysShow.named("Always show").description("Show hitboxes without pressing F3+B"),
         showOn.named("Show on").description("Every entity, or only the one you're aiming at"),
         showOwn.named("Show my hitbox").description("Show your own hitbox in third person"),
         showPlayers.named("Players").description("Show hitboxes on players"),
         showHostile.named("Hostile mobs").description("Show hitboxes on hostile mobs"),
         showPassive.named("Passive mobs").description("Show hitboxes on animals and other friendly mobs"),
         showItems.named("Items").description("Show hitboxes on dropped items"),
         showProjectiles.named("Projectiles").description("Show hitboxes on arrows, pearls, potions and the like"),
         showOther.named("Other").description("Show hitboxes on everything else (boats, minecarts, armor stands...)"),
         lineWidth.named("Line width").description("Thickness of the box lines"),
         padding.named("Padding").description("Grow the box by this much on every side"),
         fill.named("Fill").description("Fill the inside of the box"),
         fillOpacity.named("Fill opacity").description("How see-through the fill is"),
         playerColor.named("Player color").description("Box color for players"),
         hostileColor.named("Hostile color").description("Box color for hostile mobs"),
         passiveColor.named("Passive color").description("Box color for passive mobs"),
         itemColor.named("Item color").description("Box color for dropped items"),
         projectileColor.named("Projectile color").description("Box color for projectiles"),
         otherColor.named("Other color").description("Box color for everything else"),
         highlightTarget.named("Highlight target").description("Use a different color on the entity you're aiming at"),
         targetColor.named("Target color").description("Box color for the entity you're aiming at"),
         eyeLine.named("Eye height").description("Show a line at eye level"),
         eyeColor.named("Eye height color").description("Color of the eye level line"),
         lookArrow.named("Look direction").description("Show an arrow where the entity is looking"),
         lookColor.named("Look direction color").description("Color of the look arrow"),
         lookLength.named("Look direction length").description("Length of the look arrow"),
         motionArrow.named("Movement").description("Show an arrow for how the entity is moving"),
         motionColor.named("Movement color").description("Color of the movement arrow"),
         dragonParts.named("Ender dragon parts").description("Show the separate hitboxes of the ender dragon's body parts"));
   }

   /** Whether this module draws the hitboxes instead of Minecraft. */
   public static boolean isActive() {
      return enabled.value;
   }

   /** Whether hitboxes should be on even though F3+B is off. */
   public static boolean forceShow() {
      return enabled.value && alwaysShow.value;
   }

   /** Minecraft decides whether to draw hitboxes only when its debug options change, so ask it again when ours change. */
   private static void refreshIfChanged() {
      String state = String.valueOf(forceShow());
      if (!state.equals(lastForceState)) {
         lastForceState = state;
         Minecraft mc = Minecraft.getInstance();
         if (mc.levelRenderer != null && mc.levelRenderer.debugRenderer != null) {
            mc.levelRenderer.debugRenderer.refreshRendererList();
         }
      }
   }

   private static Entity target() {
      return Minecraft.getInstance().hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
   }

   /** Draws one entity's hitbox; replaces vanilla's drawing while the module is on. */
   public static void draw(Entity entity, float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (entity == mc.getCameraEntity() && !showOwn.value) {
         return;
      }

      Entity target = target();
      boolean isTarget = entity == target;
      if (showOn.value == 1 && !isTarget) {
         return;
      }

      int color;
      if (entity instanceof Player) {
         if (!showPlayers.value) return;
         color = playerColor.value;
      } else if (entity instanceof Enemy) {
         if (!showHostile.value) return;
         color = hostileColor.value;
      } else if (entity instanceof LivingEntity) {
         if (!showPassive.value) return;
         color = passiveColor.value;
      } else if (entity instanceof ItemEntity) {
         if (!showItems.value) return;
         color = itemColor.value;
      } else if (entity instanceof Projectile) {
         if (!showProjectiles.value) return;
         color = projectileColor.value;
      } else {
         if (!showOther.value) return;
         color = otherColor.value;
      }
      if (isTarget && highlightTarget.value) {
         color = targetColor.value;
      }

      // Draw at the smoothed position Minecraft renders the entity at.
      Vec3 offset = entity.getPosition(partialTick).subtract(entity.position());
      AABB box = entity.getBoundingBox().move(offset).inflate(padding.value);
      Gizmos.cuboid(box, style(color));

      if (dragonParts.value && entity instanceof EnderDragon dragon) {
         for (EnderDragonPart part : dragon.getSubEntities()) {
            Vec3 partOffset = part.getPosition(partialTick).subtract(part.position());
            Gizmos.cuboid(part.getBoundingBox().move(partOffset).inflate(padding.value), style(color));
         }
      }

      Vec3 pos = entity.getPosition(partialTick);
      if (eyeLine.value && entity instanceof LivingEntity) {
         double eyeY = pos.y + entity.getEyeHeight();
         AABB eye = new AABB(box.minX, eyeY - 0.01, box.minZ, box.maxX, eyeY + 0.01, box.maxZ);
         Gizmos.cuboid(eye, GizmoStyle.stroke(eyeColor.value, lineWidth.value));
      }

      if (lookArrow.value && entity instanceof LivingEntity) {
         Vec3 eyes = pos.add(0.0, entity.getEyeHeight(), 0.0);
         Gizmos.arrow(eyes, eyes.add(entity.getViewVector(partialTick).scale(lookLength.value)), lookColor.value, lineWidth.value);
      }

      if (motionArrow.value) {
         Vec3 motion = entity.getDeltaMovement();
         if (motion.lengthSqr() > 1.0E-4) {
            Gizmos.arrow(pos, pos.add(motion.scale(4.0)), motionColor.value, lineWidth.value);
         }
      }
   }

   private static GizmoStyle style(int color) {
      if (!fill.value) {
         return GizmoStyle.stroke(color, lineWidth.value);
      }
      int alpha = Math.round((color >>> 24) * fillOpacity.value);
      return GizmoStyle.strokeAndFill(color, lineWidth.value, alpha << 24 | color & 0xFFFFFF);
   }

   public void tick() {
      refreshIfChanged();
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      Minecraft.getInstance().execute(HitboxesMod::refreshIfChanged);
   }
}
