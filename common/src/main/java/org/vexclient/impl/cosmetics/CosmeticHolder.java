package org.vexclient.impl.cosmetics;

/** Added to AvatarRenderState: the hat, wings and pets this player is wearing (ids, or null). */
public interface CosmeticHolder {
   String vex$hat();

   String vex$wings();

   /** The pet on the left shoulder. */
   String vex$pet();

   /** The pet on the right shoulder. */
   String vex$pet2();

   void vex$setOutfit(String hat, String wings, String pet, String pet2);

   /** Menus: draw only the cosmetic, centred on the entity's middle (the player itself is hidden). */
   boolean vex$showcase();

   void vex$setShowcase(boolean showcase);
}
