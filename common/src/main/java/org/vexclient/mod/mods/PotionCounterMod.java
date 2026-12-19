package org.vexclient.mod.mods;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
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

/** Counts the potions in your inventory, shown next to a potion icon. */
public class PotionCounterMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty splashOnly = Property.bool(false);
   private static final ModLayout layout = new ModLayout(80, 32);
   private static final int ICON = 32;
   private static ItemStack icon;

   public PotionCounterMod() {
      super((new ModSpec("Potion Counter", "potioncounter")).description("Shows how many potions are in your inventory").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         splashOnly.named("Splash potions only").description("Only count splash potions"),
         layout.prop());
   }

   private static ItemStack icon() {
      if (icon == null) {
         icon = new ItemStack(Items.SPLASH_POTION);
         icon.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.HEALING));
      }
      return icon;
   }

   private static int countPotions() {
      LocalPlayer player = VexClient.client.player;
      if (player == null) {
         return 0;
      }

      Inventory inventory = player.getInventory();
      int count = 0;
      for (int i = 0; i < inventory.getContainerSize(); ++i) {
         ItemStack stack = inventory.getItem(i);
         boolean potion = stack.is(Items.SPLASH_POTION) || !splashOnly.value && (stack.is(Items.POTION) || stack.is(Items.LINGERING_POTION));
         if (potion) {
            count += stack.getCount();
         }
      }
      return count;
   }

   public void renderHud(RenderScope scope) {
      this.draw(scope, countPotions());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 12);
   }

   private void draw(RenderScope scope, int count) {
      scope.getMatrixStack().push();
      scope.getMatrixStack().scale(2.0F, 2.0F);
      scope.drawItem((ItemStackRef)(Object)icon(), 0, 0);
      scope.getMatrixStack().pop();
      String text = String.valueOf(count);
      int textY = (ICON - Fonts.getHeight()) / 2;
      scope.drawText(text, ICON + 4, textY, layout.font.value, layout.fgColor.value);
      layout.width = ICON + 4 + Fonts.getWidth(text, layout.font.value);
      layout.height = ICON;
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
