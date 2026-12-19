package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** PvP Visuals: clears up the screen in fights. Each part can be turned on or off on its own. */
public class PvpVisualsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty lowShield = Property.bool(true);
   private static final FloatProperty shieldHeight = Property.floatProp(0.2F).range(0.0F, 0.5F, 0.05F);
   private static final BoolProperty lowFire = Property.bool(true);
   private static final FloatProperty fireHeight = Property.floatProp(0.3F).range(0.0F, 0.6F, 0.05F);
   private static final IntProperty groundFireHeight = Property.integer(35).range(10, 95, 5).unit("%");
   private static final BoolProperty smallTotem = Property.bool(true);
   private static final FloatProperty totemSize = Property.floatProp(0.5F).range(0.1F, 1.0F, 0.05F).unit("×");
   private static final BoolProperty noNausea = Property.bool(true);
   private static final BoolProperty noDarkness = Property.bool(true);
   private static final BoolProperty noPumpkin = Property.bool(true);
   private static final BoolProperty noExplosionSounds = Property.bool(false);
   private static final BoolProperty noTotemSounds = Property.bool(false);

   public PvpVisualsMod() {
      super((new ModSpec("PvP Visuals", "pvpvisuals")).description("Clears up the screen in fights").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         lowShield.named("Low shield").description("Hold your shield lower so it blocks less of the screen"),
         shieldHeight.named("Shield lowering").description("How far down the shield goes"),
         lowFire.named("Low fire").description("Lower the fire on your screen when you're burning, and fire on the ground"),
         fireHeight.named("Fire lowering").description("How far down the fire on your screen goes"),
         groundFireHeight.named("Ground fire height").description("How tall fire on the ground is, compared to normal"),
         smallTotem.named("Small totem pop").description("Shrink the totem that flies up when one pops"),
         totemSize.named("Totem pop size").description("How big the popping totem is"),
         noNausea.named("No nausea").description("Remove the nausea screen wobble"),
         noDarkness.named("No darkness").description("Remove the darkness effect from Wardens and sculk shriekers"),
         noPumpkin.named("No pumpkin blur").description("Remove the overlay when wearing a carved pumpkin"),
         noExplosionSounds.named("No explosion sounds").description("Mute explosions: TNT, crystals, anchors, creepers and the like"),
         noTotemSounds.named("No totem pop sounds").description("Mute the sound of a totem popping"));
   }

   /** How far to lower the item held in this arm: the shield setting if it's a shield, else 0. */
   public static float shieldOffset(HumanoidArm arm) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (!enabled.value || !lowShield.value || player == null) {
         return 0.0F;
      }
      ItemStack stack = arm == player.getMainArm() ? player.getMainHandItem() : player.getOffhandItem();
      return stack.is(Items.SHIELD) ? shieldHeight.value : 0.0F;
   }

   public static float fireOffset() {
      return enabled.value && lowFire.value ? fireHeight.value : 0.0F;
   }

   /**
    * Fire on the ground is lowered by squashing the fire texture as it loads (see TextureTweaks);
    * changing Low fire or the height reloads textures once.
    */
   private static final int LOW_FIRE_MIN = 10;
   private static final int LOW_FIRE_MAX = 95;
   private static final int LOW_FIRE_STEP = 5;

   /** The chosen ground fire height, snapped to a step of the slider. */
   private static int groundFirePercent() {
      int pct = Math.max(LOW_FIRE_MIN, Math.min(LOW_FIRE_MAX, groundFireHeight.value));
      return LOW_FIRE_MIN + Math.round((pct - LOW_FIRE_MIN) / (float)LOW_FIRE_STEP) * LOW_FIRE_STEP;
   }

   /** How tall the fire texture should be, in percent (100 = normal fire). */
   public static int fireTexturePercent() {
      return enabled.value && lowFire.value ? groundFirePercent() : 100;
   }

   /** Whether to mute this sound: explosions or totem pops, if those are switched on. */
   public static boolean muteSound(Identifier sound) {
      if (!enabled.value || sound == null || !sound.getNamespace().equals("minecraft")) {
         return false;
      }
      String path = sound.getPath();
      if (noTotemSounds.value && path.equals("item.totem.use")) {
         return true;
      }
      return noExplosionSounds.value && (path.equals("entity.generic.explode") || path.endsWith(".explode") || path.equals("entity.dragon_fireball.explode"));
   }

   /** Scale for the popping totem animation (1 = normal size). */
   public static float totemScale() {
      return enabled.value && smallTotem.value ? totemSize.value : 1.0F;
   }

   /** Whether to hide this effect from your own screen (the effect itself still applies). */
   public static boolean hideEffect(LivingEntity entity, Holder<MobEffect> effect) {
      if (!enabled.value || entity != Minecraft.getInstance().player) {
         return false;
      }
      return noNausea.value && effect == MobEffects.NAUSEA || noDarkness.value && effect == MobEffects.DARKNESS;
   }

   /** Whether to skip a full-screen overlay: the carved pumpkin's. */
   public static boolean hideOverlay(Identifier texture) {
      return enabled.value && noPumpkin.value && texture != null && texture.getPath().contains("pumpkinblur");
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
