package org.vexclient.impl.features;

/**
 * Item Physics per-item state. Added to dropped items (ItemEntity) to remember how far they have
 * tumbled between frames, and to their render state to pass that angle to the renderer.
 */
public interface ItemPhysicsState {
   /** Tumble angle in degrees, around the item's sideways axis. */
   float vex$getTilt();

   void vex$setTilt(float tilt);

   /** When the angle was last updated (System.nanoTime), or 0 if never. */
   long vex$getLastUpdate();

   void vex$setLastUpdate(long nanos);
}
