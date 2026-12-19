package org.vexclient.impl.features.mixins.entity;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Saturation: reads and sets the exhaustion Minecraft keeps private. */
@Mixin(FoodData.class)
public interface FoodDataAccessor {
   @Accessor("exhaustionLevel")
   float vex$getExhaustion();

   @Accessor("exhaustionLevel")
   void vex$setExhaustion(float value);
}
