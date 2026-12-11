package org.vexclient.mod.mods;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** Your inventory's 27 main slots (not the hotbar) on the HUD, so you can see what's in it while playing. */
public class InventoryHudMod extends Mod implements HudMod {
   private static final int SLOT = 18;
   private static final int COLUMNS = 9;
   private static final int ROWS = 3;
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showSlots = Property.bool(true);
   private static final BoolProperty hideWhenEmpty = Property.bool(false);
   private static final ModLayout layout = new ModLayout(SLOT * COLUMNS + 4, SLOT * ROWS + 4);
   private static ItemStack[] demo;

   public InventoryHudMod() {
      super((new ModSpec("Inventory HUD", "inventoryhud")).description("Shows what's in your inventory on your HUD").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showSlots.named("Show slots").description("Draw a faint box behind each slot"),
         hideWhenEmpty.named("Hide when empty").description("Show nothing when your inventory (outside the hotbar) is empty"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      LocalPlayer player = VexClient.client.player;
      if (player == null) {
         return;
      }
      Inventory inventory = player.getInventory();
      ItemStack[] stacks = new ItemStack[COLUMNS * ROWS];
      boolean any = false;
      for (int i = 0; i < stacks.length; ++i) {
         // Slots 9-35 are the main inventory; 0-8 are the hotbar.
         stacks[i] = inventory.getItem(COLUMNS + i);
         any |= !stacks[i].isEmpty();
      }
      if (!any && hideWhenEmpty.value) {
         layout.width = 0;
         layout.height = 0;
         return;
      }
      this.draw(scope, stacks);
   }

   public void renderDummy(RenderScope scope) {
      if (demo == null) {
         demo = new ItemStack[COLUMNS * ROWS];
         for (int i = 0; i < demo.length; ++i) {
            demo[i] = ItemStack.EMPTY;
         }
         demo[0] = new ItemStack(Items.GOLDEN_APPLE, 12);
         demo[1] = new ItemStack(Items.ENDER_PEARL, 16);
         demo[2] = new ItemStack(Items.COBBLESTONE, 64);
         demo[4] = new ItemStack(Items.ARROW, 48);
         demo[9] = new ItemStack(Items.DIAMOND_SWORD);
         demo[13] = new ItemStack(Items.WATER_BUCKET);
         demo[20] = new ItemStack(Items.COOKED_BEEF, 32);
      }
      this.draw(scope, demo);
   }

   private void draw(RenderScope scope, ItemStack[] stacks) {
      for (int i = 0; i < stacks.length; ++i) {
         int x = 2 + i % COLUMNS * SLOT;
         int y = 2 + i / COLUMNS * SLOT;
         if (showSlots.value) {
            scope.drawRoundedRectangle(x, y, SLOT - 1, SLOT - 1, 2, 0x22FFFFFF);
         }
         ItemStack stack = stacks[i];
         if (stack.isEmpty()) {
            continue;
         }
         scope.drawItem((ItemStackRef)(Object)stack, x, y);
         if (stack.getCount() > 1) {
            String count = String.valueOf(stack.getCount());
            float s = 0.6F;
            int tx = x + SLOT - 1 - (int)(Fonts.getWidth(count, layout.font.value) * s);
            int ty = y + SLOT - 1 - (int)(Fonts.getHeight() * s);
            scope.drawText(s, count, tx + 1, ty + 1, layout.font.value, 0xFF3F3F3F);
            scope.drawText(s, count, tx, ty, layout.font.value, layout.fgColor.value);
         }
      }
      layout.width = SLOT * COLUMNS + 4;
      layout.height = SLOT * ROWS + 4;
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
