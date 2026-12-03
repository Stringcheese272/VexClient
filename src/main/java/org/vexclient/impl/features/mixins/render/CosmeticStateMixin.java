package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.vexclient.impl.cosmetics.CosmeticHolder;

@Mixin(AvatarRenderState.class)
public class CosmeticStateMixin implements CosmeticHolder {
   @Unique
   private String vex$hat;
   @Unique
   private String vex$wings;
   @Unique
   private String vex$pet;
   @Unique
   private String vex$pet2;
   @Unique
   private boolean vex$showcase;

   @Override
   public boolean vex$showcase() {
      return this.vex$showcase;
   }

   @Override
   public void vex$setShowcase(boolean showcase) {
      this.vex$showcase = showcase;
   }

   @Override
   public String vex$hat() {
      return this.vex$hat;
   }

   @Override
   public String vex$wings() {
      return this.vex$wings;
   }

   @Override
   public String vex$pet() {
      return this.vex$pet;
   }

   @Override
   public String vex$pet2() {
      return this.vex$pet2;
   }

   @Override
   public void vex$setOutfit(String hat, String wings, String pet, String pet2) {
      this.vex$hat = hat;
      this.vex$wings = wings;
      this.vex$pet = pet;
      this.vex$pet2 = pet2;
   }
}
