package org.vexclient.mod.mods;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Crossbow Tweaks: resize the crossbow in your hand, and color the crossbow itself by its charge
 * status: one color while you draw it, another once it's ready, another while it's loaded.
 */
public class CrossbowTweaksMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final FloatProperty size = Property.floatProp(1.0F).range(0.3F, 1.5F, 0.05F).unit("×");
   private static final BoolProperty chargeColors = Property.bool(true);
   private static final ColorProperty chargingColor = Property.color(0xFFFFAA00);
   private static final ColorProperty chargedColor = Property.color(0xFF55FF55);
   private static final ColorProperty loadedColor = Property.color(0xFF6CE4EB);
   private static final FloatProperty strength = Property.floatProp(0.7F).range(0.1F, 1.0F, 0.05F);
   /** Tint lists handed to the renderer for colored crossbows, with their color. Arrays hash by identity. */
   private static final Map<int[], Integer> TINTED = Collections.synchronizedMap(new WeakHashMap<>());
   /** The color of the item being submitted right now (0 = none). */
   private static int submitting;

   public CrossbowTweaksMod() {
      super((new ModSpec("Crossbow Tweaks", "crossbowtweaks")).description("Crossbow size and charge status colors").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         size.named("Crossbow size").description("How big the crossbow in your hand looks"),
         chargeColors.named("Charge colors").description("Color the crossbow by its charge status"),
         chargingColor.named("Charging color").description("While you're drawing the crossbow, getting stronger as it charges"),
         chargedColor.named("Charged color").description("Once it's drawn far enough to load"),
         loadedColor.named("Loaded color").description("While it's loaded and ready to fire"),
         strength.named("Color strength").description("How strongly the crossbow is colored"));
   }

   /** How much to scale the item held in this arm: the crossbow size, or 1 for anything else. */
   public static float handScale(HumanoidArm arm) {
      if (!enabled.value) {
         return 1.0F;
      }
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return 1.0F;
      }
      ItemStack stack = arm == player.getMainArm() ? player.getMainHandItem() : player.getOffhandItem();
      return stack.is(Items.CROSSBOW) ? size.value : 1.0F;
   }

   /** The color to tint this item with when drawn for this owner, or 0 for none. Only your own crossbows. */
   public static int tintFor(ItemStack stack, Object owner) {
      if (!enabled.value || !chargeColors.value || stack == null || !stack.is(Items.CROSSBOW)) {
         return 0;
      }
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null || owner != player) {
         return 0;
      }
      if (player.isUsingItem() && player.getUseItem() == stack) {
         int duration = Math.max(1, CrossbowItem.getChargeDuration(stack, player));
         float progress = Math.min(1.0F, (float)player.getTicksUsingItem() / duration);
         return progress >= 1.0F ? mix(chargedColor.value, strength.value) : mix(chargingColor.value, strength.value * (0.6F + 0.4F * progress));
      }
      return CrossbowItem.isCharged(stack) ? mix(loadedColor.value, strength.value) : 0;
   }

   /** White blended toward the color by this much: what the crossbow's texture is multiplied by. */
   private static int mix(int color, float amount) {
      float t = Math.max(0.0F, Math.min(1.0F, amount));
      int r = Math.round(255 + (ARGB.red(color) - 255) * t);
      int g = Math.round(255 + (ARGB.green(color) - 255) * t);
      int b = Math.round(255 + (ARGB.blue(color) - 255) * t);
      return ARGB.color(255, r, g, b);
   }

   // ---------- Passing the color through Minecraft's item rendering ----------

   public static void beginSubmit(int tint) {
      submitting = tint;
   }

   public static void endSubmit() {
      submitting = 0;
   }

   /** While a colored crossbow is submitted, gives its tint list a marked copy the renderer can recognise. */
   public static int[] markTints(int[] tints) {
      if (submitting == 0) {
         return tints;
      }
      int[] marked = tints == null ? new int[0] : tints.clone();
      TINTED.put(marked, submitting);
      return marked;
   }

   /** The face color, multiplied by the crossbow's tint if this tint list belongs to a colored crossbow. */
   public static int applyTint(int[] tints, int color) {
      Integer tint = tintOf(tints);
      return tint == null ? color : ARGB.multiply(color, tint);
   }

   /** The charge tint of a colored crossbow's tint list, or null. */
   public static Integer tintOf(int[] tints) {
      return tints == null || TINTED.isEmpty() ? null : TINTED.get(tints);
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
