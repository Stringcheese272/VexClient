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
   private static final BoolProperty smallTotem = Property.bool(true);
   private static final FloatProperty totemSize = Property.floatProp(0.5F).range(0.1F, 1.0F, 0.05F).unit("×");
   private static final BoolProperty noNausea = Property.bool(true);
   private static final BoolProperty noDarkness = Property.bool(true);
   private static final BoolProperty noPumpkin = Property.bool(true);

   public PvpVisualsMod() {
      super((new ModSpec("PvP Visuals", "pvpvisuals")).description("Clears up the screen in fights").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         lowShield.named("Low shield").description("Hold your shield lower so it blocks less of the screen"),
         shieldHeight.named("Shield lowering").description("How far down the shield goes"),
         lowFire.named("Low fire").description("Lower the fire on your screen when you're burning, and fire on the ground"),
         fireHeight.named("Fire lowering").description("How far down the fire goes"),
         smallTotem.named("Small totem pop").description("Shrink the totem that flies up when one pops"),
         totemSize.named("Totem pop size").description("How big the popping totem is"),
         noNausea.named("No nausea").description("Remove the nausea screen wobble"),
         noDarkness.named("No darkness").description("Remove the darkness effect from Wardens and sculk shriekers"),
         noPumpkin.named("No pumpkin blur").description("Remove the overlay when wearing a carved pumpkin"));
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
    * Fire blocks are lowered by VexClient's built-in "Low Fire" pack, which Low fire switches on and
    * off. It's hidden from the Resource Packs screen so it can only be changed here.
    */
   private static final Identifier LOW_FIRE_PACK = Identifier.fromNamespaceAndPath("vexclient", "lowfire");
   private static String lowFirePackId;
   private static int checkTicks;

   /** Registers the Low Fire pack. Call once while the mod loads, before resources load. */
   public static void registerLowFirePack() {
      FabricLoader.getInstance().getModContainer("vexclient").ifPresent((mod) ->
         ResourceManagerHelper.registerBuiltinResourcePack(LOW_FIRE_PACK, mod, Component.literal("VexClient Low Fire"), ResourcePackActivationType.NORMAL));
   }

   /** The Low Fire pack's id in the pack list, or null if it isn't there. */
   public static String lowFirePackId() {
      if (lowFirePackId == null) {
         for (String available : Minecraft.getInstance().getResourcePackRepository().getAvailableIds()) {
            if (available.contains(LOW_FIRE_PACK.getNamespace()) && available.contains(LOW_FIRE_PACK.getPath())) {
               lowFirePackId = available;
               break;
            }
         }
      }
      return lowFirePackId;
   }

   public static boolean isLowFirePack(String id) {
      return id != null && id.equals(lowFirePackId());
   }

   /** Whether the Low Fire pack should be on. */
   public static boolean lowFirePackWanted() {
      return enabled.value && lowFire.value;
   }

   /**
    * Runs every tick: about once a second makes sure the Low Fire pack is on exactly when PvP
    * Visuals and Low fire are, and reloads resources if it had to change it (block shapes only
    * change on a reload).
    */
   public static void update() {
      if (checkTicks-- > 0) {
         return;
      }
      checkTicks = 20;
      Minecraft mc = Minecraft.getInstance();
      String id = lowFirePackId();
      PackRepository packs = mc.getResourcePackRepository();
      boolean wanted = lowFirePackWanted();
      if (id == null || packs.getSelectedIds().contains(id) == wanted) {
         return;
      }
      if (wanted) {
         packs.addPack(id);
      } else {
         packs.removePack(id);
      }
      // Saves the pack list and reloads resources.
      mc.options.updateResourcePacks(packs);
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
