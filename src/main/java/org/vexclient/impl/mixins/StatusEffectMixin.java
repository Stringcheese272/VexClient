package org.vexclient.impl.mixins;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.Gui;
import net.minecraft.core.Holder;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.asset.SpriteRef;
import org.vexclient.common.ref.game.EffectRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({MobEffectInstance.class})
public abstract class StatusEffectMixin implements EffectRef {
   @Shadow
   public abstract boolean showIcon();

   @Shadow
   public abstract boolean isInfiniteDuration();

   @Shadow
   public abstract int getDuration();

   @Shadow
   public abstract Holder<MobEffect> getEffect();

   public boolean shouldShowIcon() {
      return this.showIcon();
   }

   public boolean isInfinite() {
      return this.isInfiniteDuration();
   }

   public SpriteRef getIcon() {
      return null;
   }

   public IdentifierRef getIconId() {
      Identifier id = org.vexclient.impl.compat.McCompat.mobEffectSprite(this.getEffect());
      return IdentifierRef.of(id.getNamespace(), "textures/" + id.getPath() + ".png");
   }

   public String getInfiniteText() {
      return "∞";
   }

   public int getDurationSeconds() {
      return this.getDuration() / 20;
   }
}
