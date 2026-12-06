package org.vexclient.mod.mods;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.impl.ui.Screens;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Inventories and chests at their own GUI scale, and tinted.
 *
 * The size is a GUI scale used only while a container screen is open (so slots, text and clicks all
 * line up, the same as changing GUI Scale in the options), and put back as soon as it closes.
 */
public class InventoryResizeMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final IntProperty size = Property.integer(2).range(1, 6);
   private static final ColorProperty color = Property.color(0xFFFFFFFF);
   private static final String CONTAINER_TEXTURES = "textures/gui/container/";
   /** True while the window's GUI scale is ours rather than the one from the options. */
   private static boolean overridden;

   public InventoryResizeMod() {
      super((new ModSpec("Inventory Resize", "inventoryresize")).description("Change the size and color of your inventory and chests").version("v0.1.0").tags("Visuals", "HUD"),
         enabled.named("Enabled"),
         size.named("Size").description("GUI scale for inventories and chests; capped at the biggest your window fits"),
         color.named("Color").description("Tint for the inventory background; white leaves it as it is"));
   }

   private static boolean isContainer(Screen screen) {
      return screen instanceof AbstractContainerScreen;
   }

   private static int vanillaScale(Minecraft mc) {
      return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.options.forceUnicodeFont().get());
   }

   /** The GUI scale this screen should be shown at. */
   private static int targetScale(Minecraft mc, Screen screen) {
      int vanilla = vanillaScale(mc);
      if (!enabled.value || !isContainer(screen)) {
         return vanilla;
      }
      int max = mc.getWindow().calculateScale(0, mc.options.forceUnicodeFont().get());
      return Math.max(1, Math.min(size.value, max));
   }

   /**
    * Called as a screen is laid out. If it needs a different GUI scale, switches to it and lays the
    * screen out again at that size, and returns true so the first layout is skipped.
    */
   public static boolean beforeInit(Screen screen) {
      if (!isContainer(screen) && !overridden) {
         return false;
      }
      Minecraft mc = Minecraft.getInstance();
      Window window = mc.getWindow();
      int target = targetScale(mc, screen);
      if (window.getGuiScale() == target) {
         return false;
      }
      window.setGuiScale(target);
      overridden = target != vanillaScale(mc);
      screen.init(window.getGuiScaledWidth(), window.getGuiScaledHeight());
      return true;
   }

   /** A container screen closed: back to the normal GUI scale straight away. */
   public static void restore() {
      if (!overridden) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      overridden = false;
      mc.getWindow().setGuiScale(vanillaScale(mc));
   }

   /** Every client tick: follows window resizes, setting changes and screens closing. */
   public static void update() {
      Screen screen = Screens.current();
      if (!overridden && !(enabled.value && isContainer(screen))) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      Window window = mc.getWindow();
      int target = targetScale(mc, screen);
      if (window.getGuiScale() != target) {
         window.setGuiScale(target);
         if (screen != null) {
            screen.resize(window.getGuiScaledWidth(), window.getGuiScaledHeight());
         }
      }
      overridden = target != vanillaScale(mc);
   }

   /** The color to draw a GUI texture with: container backgrounds get the tint. */
   public static int tint(String path, int argb) {
      int tint = color.value;
      if (!enabled.value || tint == 0xFFFFFFFF || !path.startsWith(CONTAINER_TEXTURES) || !isContainer(Screens.current())) {
         return argb;
      }
      int a = (argb >>> 24) * (tint >>> 24) / 255;
      int r = (argb >> 16 & 255) * (tint >> 16 & 255) / 255;
      int g = (argb >> 8 & 255) * (tint >> 8 & 255) / 255;
      int b = (argb & 255) * (tint & 255) / 255;
      return a << 24 | r << 16 | g << 8 | b;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
