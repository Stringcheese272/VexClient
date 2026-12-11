package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Scroll a tooltip with the mouse wheel while you hover an item, so long ones (shulker boxes, books,
 * heavily enchanted gear) can be read to the end.
 */
public class ScrollableTooltipsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty onlyLong = Property.bool(true);
   private static final IntProperty speed = Property.integer(12).range(4, 40);
   /** How far the tooltip has been scrolled (pixels, up is negative). */
   private static int offset;
   /** When a tooltip was last drawn, and its size and the screen's then. */
   private static long shownAt;
   private static int lastHeight;
   private static int lastScreenHeight;
   private static int lastMouseX = Integer.MIN_VALUE;
   private static int lastMouseY = Integer.MIN_VALUE;

   public ScrollableTooltipsMod() {
      super((new ModSpec("Scrollable Tooltips", "scrolltooltips")).description("Scroll long item tooltips with the mouse wheel").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"),
         onlyLong.named("Only long tooltips").description("Only scroll tooltips taller than the screen, so the wheel still scrolls menus"),
         speed.named("Scroll speed").description("How far one notch of the wheel moves the tooltip"));
   }

   /** Called as a tooltip is placed: shifts it by the scroll, and starts over for a new item. */
   public static int shift(int mouseX, int mouseY, int tooltipHeight, int screenHeight) {
      long now = System.currentTimeMillis();
      // The mouse moved to something else, or no tooltip for a while: back to the top.
      if (now - shownAt > 250L || Math.abs(mouseX - lastMouseX) > 2 || Math.abs(mouseY - lastMouseY) > 2) {
         offset = 0;
      }
      shownAt = now;
      lastHeight = tooltipHeight;
      lastScreenHeight = screenHeight;
      lastMouseX = mouseX;
      lastMouseY = mouseY;
      return enabled.value ? offset : 0;
   }

   /** The mouse wheel turned; true if it moved a tooltip (so nothing else should scroll). */
   public static boolean scroll(double amount) {
      if (!enabled.value || System.currentTimeMillis() - shownAt > 150L || amount == 0.0) {
         return false;
      }
      boolean tooLong = lastHeight + 8 > lastScreenHeight;
      if (onlyLong.value && !tooLong) {
         return false;
      }
      offset += (int)Math.signum(amount) * speed.value;
      // Not past the top or the bottom of the tooltip.
      int room = Math.max(0, lastHeight + 8 - lastScreenHeight);
      offset = Math.max(-room - 8, Math.min(lastScreenHeight / 2, offset));
      return true;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      offset = 0;
   }
}
