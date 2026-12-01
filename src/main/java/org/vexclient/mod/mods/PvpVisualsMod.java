package org.vexclient.mod.mods;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;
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
    * Fire blocks are lowered by VexClient's built-in "Low Fire" packs, one for each Ground fire
    * height. Low fire switches on the one for the chosen height. They're hidden from the Resource
    * Packs screen so they can only be changed here.
    */
   private static final String LOW_FIRE_PREFIX = "lowfire_";
   private static final int LOW_FIRE_MIN = 10;
   private static final int LOW_FIRE_MAX = 95;
   private static final int LOW_FIRE_STEP = 5;
   private static final java.util.Map<Integer, String> lowFirePackIds = new java.util.HashMap<>();
   private static int checkTicks;
   private static int settledPercent = -1;

   /** Registers the Low Fire packs. Call once while the mod loads, before resources load. */
   public static void registerLowFirePack() {
      FabricLoader.getInstance().getModContainer("vexclient").ifPresent((mod) -> {
         for (int pct = LOW_FIRE_MIN; pct <= LOW_FIRE_MAX; pct += LOW_FIRE_STEP) {
            Identifier id = Identifier.fromNamespaceAndPath("vexclient", LOW_FIRE_PREFIX + pct);
            ResourceManagerHelper.registerBuiltinResourcePack(id, mod, Component.literal("VexClient Low Fire " + pct + "%"), ResourcePackActivationType.NORMAL);
         }
      });
   }

   /** The chosen ground fire height, snapped to one of the packs. */
   private static int groundFirePercent() {
      int pct = Math.max(LOW_FIRE_MIN, Math.min(LOW_FIRE_MAX, groundFireHeight.value));
      return LOW_FIRE_MIN + Math.round((pct - LOW_FIRE_MIN) / (float)LOW_FIRE_STEP) * LOW_FIRE_STEP;
   }

   /** The height (percent) a pack id is for, or -1 if it isn't one of the Low Fire packs. */
   private static int lowFirePercent(String id) {
      if (id == null || !id.contains("vexclient")) {
         return -1;
      }
      int at = id.lastIndexOf(LOW_FIRE_PREFIX);
      if (at < 0) {
         return -1;
      }
      try {
         return Integer.parseInt(id.substring(at + LOW_FIRE_PREFIX.length()));
      } catch (NumberFormatException e) {
         return -1;
      }
   }

   /** The id in the pack list of the Low Fire pack for the chosen height, or null if it isn't there. */
   public static String lowFirePackId() {
      int pct = groundFirePercent();
      String cached = lowFirePackIds.get(pct);
      if (cached == null) {
         for (String available : Minecraft.getInstance().getResourcePackRepository().getAvailableIds()) {
            if (lowFirePercent(available) == pct) {
               cached = available;
               lowFirePackIds.put(pct, available);
               break;
            }
         }
      }
      return cached;
   }

   public static boolean isLowFirePack(String id) {
      return lowFirePercent(id) >= 0;
   }

   /** Whether the Low Fire pack should be on. */
   public static boolean lowFirePackWanted() {
      return enabled.value && lowFire.value;
   }

   /**
    * Runs every tick: about once a second makes sure exactly the right Low Fire pack is on (none
    * unless PvP Visuals and Low fire are), and reloads resources if it had to change anything
    * (block shapes only change on a reload).
    */
   public static void update() {
      if (checkTicks-- > 0) {
         return;
      }
      checkTicks = 20;
      // While the height slider is still being dragged, wait for it to settle before reloading.
      int pct = groundFirePercent();
      if (pct != settledPercent) {
         settledPercent = pct;
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      String id = lowFirePackId();
      if (id == null) {
         return;
      }
      PackRepository packs = mc.getResourcePackRepository();
      boolean wanted = lowFirePackWanted();
      boolean changed = false;
      for (String selected : java.util.List.copyOf(packs.getSelectedIds())) {
         if (isLowFirePack(selected) && (!wanted || !selected.equals(id))) {
            packs.removePack(selected);
            changed = true;
         }
      }
      if (wanted && !packs.getSelectedIds().contains(id)) {
         packs.addPack(id);
         changed = true;
      }
      if (changed) {
         // Saves the pack list and reloads resources.
         mc.options.updateResourcePacks(packs);
      }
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
