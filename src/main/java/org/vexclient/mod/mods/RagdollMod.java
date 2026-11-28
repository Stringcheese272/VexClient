package org.vexclient.mod.mods;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.impl.features.ragdoll.Ragdolls;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Ragdoll: entities that die go limp and fall with physics instead of tipping over, keeping their
 * own look (players keep their skin). Optionally their limbs come off. Only on your screen.
 */
public class RagdollMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty onlyMyKills = Property.bool(true);
   private static final BoolProperty players = Property.bool(true);
   private static final BoolProperty hostile = Property.bool(true);
   private static final BoolProperty passive = Property.bool(true);
   private static final BoolProperty other = Property.bool(true);
   private static final BoolProperty limbsFallOff = Property.bool(false);
   private static final FloatProperty duration = Property.floatProp(6.0F).range(2.0F, 20.0F, 0.5F).unit("s");
   private static final FloatProperty fling = Property.floatProp(1.0F).range(0.0F, 3.0F, 0.1F).unit("×");

   public RagdollMod() {
      super((new ModSpec("Ragdoll", "ragdoll")).description("Entities go limp and fall with physics when they die").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         onlyMyKills.named("Only my kills").description("Only ragdoll entities you killed; off ragdolls every death you see"),
         players.named("Players").description("Ragdoll players, with their skin"),
         hostile.named("Hostile mobs").description("Ragdoll monsters like zombies and skeletons"),
         passive.named("Passive mobs").description("Ragdoll animals like cows, pigs and fish"),
         other.named("Other").description("Ragdoll everything else, like villagers and golems"),
         limbsFallOff.named("Limbs fall off").description("Arms, legs and heads come off and tumble away"),
         duration.named("Duration").description("How long ragdolls stay before disappearing"),
         fling.named("Fling").description("How hard ragdolls are knocked back by the killing hit"));
   }

   public void tick() {
      Ragdolls.tick();
   }

   public static boolean active() {
      return enabled.value;
   }

   public static boolean onlyMyKills() {
      return onlyMyKills.value;
   }

   public static boolean limbsFallOff() {
      return limbsFallOff.value;
   }

   public static float durationTicks() {
      return duration.value * 20.0F;
   }

   public static float fling() {
      return fling.value;
   }

   /** Whether this kind of entity should ragdoll. */
   public static boolean ragdollsType(Entity entity) {
      if (entity instanceof Player) {
         return players.value;
      }
      MobCategory category = entity.getType().getCategory();
      if (category == MobCategory.MONSTER) {
         return hostile.value;
      }
      if (category == MobCategory.MISC) {
         return other.value;
      }
      return passive.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e) {
         Ragdolls.clear();
      }
   }
}
