package org.vexclient.impl.features.player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import org.vexclient.common.feature.PlayerFeature;
import org.vexclient.common.ref.game.EffectRef;
import org.vexclient.common.ref.game.ItemStackRef;

public class PlayerFeatureImpl implements PlayerFeature {
   private final Minecraft mc;

   public PlayerFeatureImpl(Minecraft mc) {
      this.mc = mc;
   }

   private LocalPlayer player() {
      return this.mc.player;
   }

   public boolean hasPlayer() {
      return this.mc.player != null;
   }

   public int getX() {
      return this.hasPlayer() ? (int)this.player().getX() : 0;
   }

   public int getY() {
      return this.hasPlayer() ? (int)this.player().getY() : 0;
   }

   public int getZ() {
      return this.hasPlayer() ? (int)this.player().getZ() : 0;
   }

   public boolean isForwardPressed() {
      return this.mc.options.keyUp.isDown();
   }

   public boolean isBackPressed() {
      return this.mc.options.keyDown.isDown();
   }

   public boolean isLeftPressed() {
      return this.mc.options.keyLeft.isDown();
   }

   public boolean isRightPressed() {
      return this.mc.options.keyRight.isDown();
   }

   public boolean isJumpPressed() {
      return this.mc.options.keyJump.isDown();
   }

   public boolean isAttackPressed() {
      return this.mc.options.keyAttack.isDown();
   }

   public boolean isUsePressed() {
      return this.mc.options.keyUse.isDown();
   }

   public boolean isSneaking() {
      return this.hasPlayer() && this.player().isShiftKeyDown();
   }

   public boolean isUsingItem() {
      return this.hasPlayer() && this.player().isUsingItem();
   }

   public boolean hasHorizontalCollision() {
      return this.hasPlayer() && this.player().horizontalCollision;
   }

   public boolean isOnGround() {
      return this.hasPlayer() && this.player().onGround();
   }

   public void setSprinting(boolean sprinting) {
      if (this.hasPlayer()) {
         this.player().setSprinting(sprinting);
      }

   }

   public PlayerFeature.Velocity getVelocity() {
      if (!this.hasPlayer()) {
         return PlayerFeature.Velocity.ZERO;
      } else {
         Vec3 v = this.player().getDeltaMovement();
         return new PlayerFeature.Velocity(v.x, v.y, v.z);
      }
   }

   public float getHealth() {
      return this.hasPlayer() ? this.player().getHealth() : 0.0F;
   }

   public ItemStackRef getMainHand() {
      return wrap(this.hasPlayer() ? this.player().getMainHandItem() : ItemStack.EMPTY);
   }

   public ItemStackRef getHelmet() {
      return wrap(this.hasPlayer() ? this.player().getItemBySlot(EquipmentSlot.HEAD) : ItemStack.EMPTY);
   }

   public ItemStackRef getChestplate() {
      return wrap(this.hasPlayer() ? this.player().getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY);
   }

   public ItemStackRef getLeggings() {
      return wrap(this.hasPlayer() ? this.player().getItemBySlot(EquipmentSlot.LEGS) : ItemStack.EMPTY);
   }

   public ItemStackRef getBoots() {
      return wrap(this.hasPlayer() ? this.player().getItemBySlot(EquipmentSlot.FEET) : ItemStack.EMPTY);
   }

   public ItemStackRef getDummyMainHand() {
      return wrap(new ItemStack(Items.DIAMOND_SWORD));
   }

   public ItemStackRef getDummyHelmet() {
      return wrap(new ItemStack(Items.DIAMOND_HELMET));
   }

   public ItemStackRef getDummyChestplate() {
      return wrap(new ItemStack(Items.DIAMOND_CHESTPLATE));
   }

   public ItemStackRef getDummyLeggings() {
      return wrap(new ItemStack(Items.DIAMOND_LEGGINGS));
   }

   public ItemStackRef getDummyBoots() {
      return wrap(new ItemStack(Items.DIAMOND_BOOTS));
   }

   public List<? extends EffectRef> getActiveEffects() {
      if (!this.hasPlayer()) {
         return Collections.emptyList();
      } else {
         Collection<MobEffectInstance> effects = this.player().getActiveEffectsMap().values();
         List<EffectRef> result = new ArrayList(effects.size());

         for(MobEffectInstance instance : effects) {
            result.add((EffectRef)instance);
         }

         return result;
      }
   }

   public List<? extends EffectRef> getDummyEffects() {
      return List.of((EffectRef)(new MobEffectInstance((Holder)BuiltInRegistries.MOB_EFFECT.get(Identifier.withDefaultNamespace("speed")).get(), 12000, 2)), (EffectRef)(new MobEffectInstance((Holder)BuiltInRegistries.MOB_EFFECT.get(Identifier.withDefaultNamespace("strength")).get(), 12000, 2)), (EffectRef)(new MobEffectInstance((Holder)BuiltInRegistries.MOB_EFFECT.get(Identifier.withDefaultNamespace("fire_resistance")).get(), 12000, 2)));
   }

   private static ItemStackRef wrap(ItemStack stack) {
      return (ItemStackRef)(Object)stack;
   }
}
