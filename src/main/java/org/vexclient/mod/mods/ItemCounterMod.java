package org.vexclient.mod.mods;

import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** Counts one kind of item in your inventory (offhand included): the one you're holding, or a set kind. */
public class ItemCounterMod extends Mod implements HudMod {
   private static final String[] KINDS = {"Held item", "Arrows", "Golden apples", "Ender pearls", "Blocks", "Cobwebs", "Wind charges", "XP bottles"};
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty kind = Property.select(0, KINDS);
   private static final BoolProperty hideWhenNone = Property.bool(false);
   private static final ModLayout layout = new ModLayout(32, 34);
   private static final int ICON = 32;
   /** The last item held, for "Held item": it keeps counting while you switch to something else. */
   private static ItemStack held = ItemStack.EMPTY;

   public ItemCounterMod() {
      super((new ModSpec("Item Counter", "itemcounter")).description("Shows how many of an item you're carrying").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         kind.named("Item").description("What to count; Held item counts whatever you last held"),
         hideWhenNone.named("Hide when none").description("Show nothing when you have none of it"),
         layout.prop());
   }

   public void tick() {
      LocalPlayer player = VexClient.client.player;
      if (player != null && !player.getMainHandItem().isEmpty()) {
         held = player.getMainHandItem().copyWithCount(1);
      }
   }

   /** The item to draw, and which stacks count. */
   private static ItemStack icon() {
      return switch (kind.value) {
         case 1 -> new ItemStack(Items.ARROW);
         case 2 -> new ItemStack(Items.GOLDEN_APPLE);
         case 3 -> new ItemStack(Items.ENDER_PEARL);
         case 4 -> new ItemStack(Items.COBBLESTONE);
         case 5 -> new ItemStack(Items.COBWEB);
         case 6 -> new ItemStack(Items.WIND_CHARGE);
         case 7 -> new ItemStack(Items.EXPERIENCE_BOTTLE);
         default -> held;
      };
   }

   private static Predicate<ItemStack> counts() {
      return switch (kind.value) {
         case 1 -> s -> s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW);
         case 2 -> s -> s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
         case 4 -> s -> s.getItem() instanceof BlockItem;
         case 0 -> {
            Item item = held.getItem();
            yield s -> !held.isEmpty() && s.is(item);
         }
         default -> {
            Item item = icon().getItem();
            yield s -> s.is(item);
         }
      };
   }

   private static int count() {
      LocalPlayer player = VexClient.client.player;
      if (player == null) {
         return 0;
      }
      Predicate<ItemStack> counts = counts();
      Inventory inventory = player.getInventory();
      int count = 0;
      for (int i = 0; i < inventory.getContainerSize(); ++i) {
         ItemStack stack = inventory.getItem(i);
         if (!stack.isEmpty() && counts.test(stack)) {
            count += stack.getCount();
         }
      }
      return count;
   }

   public void renderHud(RenderScope scope) {
      int count = count();
      if (count == 0 && hideWhenNone.value || icon().isEmpty()) {
         layout.width = 0;
         layout.height = 0;
         return;
      }
      this.draw(scope, icon(), count);
   }

   public void renderDummy(RenderScope scope) {
      ItemStack icon = icon();
      this.draw(scope, icon.isEmpty() ? new ItemStack(Items.ENDER_PEARL) : icon, 16);
   }

   /** The item, with the count in big shadowed digits over its lower half (like the Totem Counter). */
   private void draw(RenderScope scope, ItemStack icon, int count) {
      scope.getMatrixStack().push();
      scope.getMatrixStack().scale(2.0F, 2.0F);
      scope.drawItem((ItemStackRef)(Object)icon, 0, 0);
      scope.getMatrixStack().pop();
      String text = String.valueOf(count);
      int color = layout.fgColor.value;
      int textWidth = Fonts.getWidth(text, layout.font.value);
      int width = Math.max(ICON, textWidth);
      int textX = (width - textWidth) / 2;
      int textY = ICON - Fonts.getHeight() + 2;
      scope.drawText(text, textX + 1, textY + 1, layout.font.value, color & 0xFF000000 | (color & 0xFCFCFC) >> 2);
      scope.drawText(text, textX, textY, layout.font.value, color);
      layout.width = width;
      layout.height = ICON + 2;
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
