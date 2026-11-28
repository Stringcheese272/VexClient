package org.vexclient.common.feature;

import java.util.List;
import org.vexclient.common.ref.game.EffectRef;
import org.vexclient.common.ref.game.ItemStackRef;

public interface PlayerFeature {
   boolean hasPlayer();

   int getX();

   int getY();

   int getZ();

   boolean isForwardPressed();

   boolean isBackPressed();

   boolean isLeftPressed();

   boolean isRightPressed();

   boolean isJumpPressed();

   boolean isAttackPressed();

   boolean isUsePressed();

   boolean isSneaking();

   boolean isUsingItem();

   boolean hasHorizontalCollision();

   boolean isOnGround();

   void setSprinting(boolean var1);

   Velocity getVelocity();

   float getHealth();

   List<? extends EffectRef> getActiveEffects();

   List<? extends EffectRef> getDummyEffects();

   ItemStackRef getMainHand();

   ItemStackRef getHelmet();

   ItemStackRef getChestplate();

   ItemStackRef getLeggings();

   ItemStackRef getBoots();

   ItemStackRef getDummyMainHand();

   ItemStackRef getDummyHelmet();

   ItemStackRef getDummyChestplate();

   ItemStackRef getDummyLeggings();

   ItemStackRef getDummyBoots();

   public static final class Velocity {
      public static final Velocity ZERO = new Velocity((double)0.0F, (double)0.0F, (double)0.0F);
      public final double x;
      public final double y;
      public final double z;

      public Velocity(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }
}
