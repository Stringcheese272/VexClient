package org.vexclient.mod.mods;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** Counts the Totems of Undying you're carrying (offhand included), shown next to a totem. */
public class TotemCounterMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty colorByCount = Property.bool(true);
   private static final ModLayout layout = new ModLayout(32, 34);
   private static final int ICON = 32;
   private static ItemStack icon;

   public TotemCounterMod() {
      super((new ModSpec("Totem Counter", "totems")).description("Shows how many totems you have").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         colorByCount.named("Color by count").description("Green with plenty of totems, turning red as you run low"),
         layout.prop());
   }

   static ItemStack icon() {
      if (icon == null) {
         icon = new ItemStack(Items.TOTEM_OF_UNDYING);
      }
      return icon;
   }

   private static int countTotems() {
      LocalPlayer player = VexClient.client.player;
      if (player == null) {
         return 0;
      }

      Inventory inventory = player.getInventory();
      int count = 0;
      for (int i = 0; i < inventory.getContainerSize(); ++i) {
         ItemStack stack = inventory.getItem(i);
         if (stack.is(Items.TOTEM_OF_UNDYING)) {
            count += stack.getCount();
         }
      }
      return count;
   }

   public void renderHud(RenderScope scope) {
      this.draw(scope, countTotems());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 8);
   }

   /** The totem, with the count in big shadowed digits over its lower half. */
   private void draw(RenderScope scope, int count) {
      scope.getMatrixStack().push();
      scope.getMatrixStack().scale(2.0F, 2.0F);
      scope.drawItem((ItemStackRef)(Object)icon(), 0, 0);
      scope.getMatrixStack().pop();
      String text = String.valueOf(count);
      int color = colorByCount.value ? countColor(count) : layout.fgColor.value;
      int textWidth = Fonts.getWidth(text, layout.font.value);
      int width = Math.max(ICON, textWidth);
      int textX = (width - textWidth) / 2;
      int textY = ICON - Fonts.getHeight() + 2;
      // Shadow, a quarter as bright as the number, so it reads over the totem.
      scope.drawText(text, textX + 1, textY + 1, layout.font.value, color & 0xFF000000 | (color & 0xFCFCFC) >> 2);
      scope.drawText(text, textX, textY, layout.font.value, color);
      layout.width = width;
      layout.height = ICON + 2;
   }

   /** Green with plenty of totems, through yellow and orange, to red when you're nearly out. */
   static int countColor(int count) {
      if (count <= 2) {
         return 0xFFFF5555;
      } else if (count <= 4) {
         return 0xFFFFAA00;
      } else if (count <= 6) {
         return 0xFFFFFF55;
      } else if (count <= 8) {
         return 0xFF00AA00;
      }
      return 0xFF55FF55;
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
