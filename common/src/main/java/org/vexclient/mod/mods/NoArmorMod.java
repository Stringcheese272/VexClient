package org.vexclient.mod.mods;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Hides armour on your screen: your own, and other players' if you like. Hats and wings then sit as if none were worn. */
public class NoArmorMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty self = Property.bool(true);
   private static final BoolProperty others = Property.bool(false);

   public NoArmorMod() {
      super((new ModSpec("No Armor", "noarmor")).description("Hides armor so you see skins and cosmetics; only on your screen").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         self.named("Yourself").description("Hide your own armor"),
         others.named("Other players").description("Hide other players' armor"));
   }

   /** Clears the armour pieces from a player's render state. Elytras, pumpkins and heads stay. */
   public static void strip(Entity entity, HumanoidRenderState state) {
      if (!enabled.value || entity == null) {
         return;
      }
      boolean mine = entity == VexClient.client.player;
      if (mine ? !self.value : !(others.value && entity instanceof Player)) {
         return;
      }
      if (isArmor(state.headEquipment)) {
         state.headEquipment = ItemStack.EMPTY;
      }
      if (isArmor(state.chestEquipment)) {
         state.chestEquipment = ItemStack.EMPTY;
      }
      if (isArmor(state.legsEquipment)) {
         state.legsEquipment = ItemStack.EMPTY;
      }
      if (isArmor(state.feetEquipment)) {
         state.feetEquipment = ItemStack.EMPTY;
      }
   }

   private static boolean isArmor(ItemStack stack) {
      if (stack.isEmpty() || stack.has(DataComponents.GLIDER)) {
         return false;
      }
      Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
      return equippable != null && equippable.assetId().isPresent();
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
