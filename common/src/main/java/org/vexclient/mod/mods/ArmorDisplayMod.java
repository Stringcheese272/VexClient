package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.feature.PlayerFeature;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.game.ItemStackRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

public class ArmorDisplayMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty useMainHand = Property.bool(true);
   private static final ModLayout layout = new ModLayout(40, 75);

   public ArmorDisplayMod() {
      super((new ModSpec("Armor Display", "armor")).description("Displays armor durability").version("v0.2.0").tags("HUD").requires(Providers.feature::player), enabled.named("Enabled"), useMainHand.named("Use Main Hand").description("Also show the item in your main hand"), layout.prop());
   }

   public void renderHud(RenderScope scope) {
      PlayerFeature player = Providers.feature.player();
      this.renderArmor(scope, player.getMainHand(), player.getHelmet(), player.getChestplate(), player.getLeggings(), player.getBoots());
   }

   public void renderDummy(RenderScope scope) {
      PlayerFeature player = Providers.feature.player();
      this.renderArmor(scope, player.getDummyMainHand(), player.getDummyHelmet(), player.getDummyChestplate(), player.getDummyLeggings(), player.getDummyBoots());
   }

   private void renderArmor(RenderScope scope, ItemStackRef mainHand, ItemStackRef helmet, ItemStackRef chestplate, ItemStackRef leggings, ItemStackRef boots) {
      int row = 0;
      if (useMainHand.value && !mainHand.isEmptyStack()) {
         row = this.renderSlot(scope, mainHand, row);
      }

      if (!helmet.isEmptyStack()) {
         row = this.renderSlot(scope, helmet, row);
      }

      if (!chestplate.isEmptyStack()) {
         row = this.renderSlot(scope, chestplate, row);
      }

      if (!leggings.isEmptyStack()) {
         row = this.renderSlot(scope, leggings, row);
      }

      if (!boots.isEmptyStack()) {
         this.renderSlot(scope, boots, row);
      }

   }

   private int renderSlot(RenderScope scope, ItemStackRef item, int row) {
      scope.drawItem(item, 0, 15 * row);
      if (item.getMaxItemDamage() > 0) {
         int remaining = item.getMaxItemDamage() - item.getItemDamage();
         scope.drawText(0.5F, String.valueOf(remaining), 17, 15 * row + 3, layout.font.value, layout.fgColor.value);
      }

      return row + 1;
   }

   /** Only draw the background box while wearing at least one piece of armor. */
   public boolean showBackground() {
      PlayerFeature player = Providers.feature.player();
      return !player.getHelmet().isEmptyStack() || !player.getChestplate().isEmptyStack() || !player.getLeggings().isEmptyStack() || !player.getBoots().isEmptyStack();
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
