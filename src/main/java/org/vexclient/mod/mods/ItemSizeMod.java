package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Makes the item in your hand smaller or bigger, and moves it around, in first person. */
public class ItemSizeMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final FloatProperty size = Property.floatProp(0.8F).range(0.1F, 2.0F, 0.05F).unit("×");
   private static final FloatProperty offsetX = Property.floatProp(0.0F).range(-1.0F, 1.0F, 0.05F);
   private static final FloatProperty offsetY = Property.floatProp(0.0F).range(-1.0F, 1.0F, 0.05F);
   private static final FloatProperty offsetZ = Property.floatProp(0.0F).range(-1.0F, 1.0F, 0.05F);

   public ItemSizeMod() {
      super((new ModSpec("Item Size", "itemsize")).description("Change the size and position of the item in your hand").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         size.named("Size").description("How big the held item is; 1× is normal"),
         offsetX.named("Left / right").description("Moves the item sideways"),
         offsetY.named("Up / down").description("Moves the item up or down"),
         offsetZ.named("Forward / back").description("Moves the item towards or away from you"));
   }

   public static boolean active() {
      return enabled.value;
   }

   /** Mirrored for the left hand, so both hands move outwards or inwards together. */
   public static float x(boolean rightHand) {
      return rightHand ? offsetX.value : -offsetX.value;
   }

   public static float y() {
      return offsetY.value;
   }

   public static float z() {
      return offsetZ.value;
   }

   public static float size() {
      return size.value;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
