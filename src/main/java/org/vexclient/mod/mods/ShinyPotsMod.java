package org.vexclient.mod.mods;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Potions shine with the enchantment glint, so they're easy to spot in your hotbar and inventory. */
public class ShinyPotsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);

   public ShinyPotsMod() {
      super((new ModSpec("Shiny Pots", "shinypots")).description("Makes potions shine like enchanted items").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"));
   }

   /** Whether this stack should get the glint because it's a potion. */
   public static boolean shines(ItemStack stack) {
      return enabled.value && (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION));
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
