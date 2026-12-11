package org.vexclient.mod.mods;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

/** Items on cooldown (ender pearls, wind charges, shields, chorus fruit...), each with a bar that runs down. */
public class CooldownsMod extends Mod implements HudMod {
   private static final int ICON = 16;
   private static final int BAR_WIDTH = 50;
   private static final int ROW = 20;
   private static final BoolProperty enabled = Property.bool(false);
   private static final ColorProperty barColor = Property.color(0xFF4FB3FF);
   private static final ModLayout layout = new ModLayout(ICON + 4 + BAR_WIDTH, ROW * 2);

   public CooldownsMod() {
      super((new ModSpec("Cooldowns", "cooldowns")).description("Shows items on cooldown, like ender pearls and shields").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         barColor.named("Bar color").description("The color of the time-left bars"),
         layout.prop());
   }

   /** One item on cooldown and how much of it is left (1 to 0). */
   private record Entry(ItemStack stack, float left) {
   }

   private static List<Entry> cooling() {
      List<Entry> out = new ArrayList<>();
      LocalPlayer player = VexClient.client.player;
      if (player == null) {
         return out;
      }
      ItemCooldowns cooldowns = player.getCooldowns();
      Inventory inventory = player.getInventory();
      Set<Item> seen = new HashSet<>();
      float partial = VexClient.client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      for (int i = 0; i < inventory.getContainerSize(); ++i) {
         ItemStack stack = inventory.getItem(i);
         if (stack.isEmpty() || !seen.add(stack.getItem())) {
            continue;
         }
         float left = cooldowns.getCooldownPercent(stack, partial);
         if (left > 0.0F) {
            out.add(new Entry(stack.copyWithCount(1), left));
         }
      }
      return out;
   }

   public void renderHud(RenderScope scope) {
      this.draw(scope, cooling());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, List.of(new Entry(new ItemStack(Items.ENDER_PEARL), 0.7F), new Entry(new ItemStack(Items.SHIELD), 0.3F)));
   }

   private void draw(RenderScope scope, List<Entry> entries) {
      for (int i = 0; i < entries.size(); ++i) {
         Entry entry = entries.get(i);
         int y = i * ROW;
         scope.drawItem((ItemStackRef)(Object)entry.stack(), 0, y + (ROW - ICON) / 2);
         int barY = y + ROW / 2 - 2;
         scope.drawRoundedRectangle(ICON + 4, barY, BAR_WIDTH, 4, 2, 0x55000000);
         scope.drawRoundedRectangle(ICON + 4, barY, Math.max(2, (int)(BAR_WIDTH * entry.left())), 4, 2, barColor.value);
      }
      layout.width = entries.isEmpty() ? 0 : ICON + 4 + BAR_WIDTH;
      layout.height = entries.size() * ROW;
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
