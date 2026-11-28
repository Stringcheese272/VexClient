package org.vexclient.mod.mods;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.mixins.OverlayTextureAccessor;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Changes the color entities flash when they take damage. Minecraft draws that flash from a small
 * overlay texture whose top half is the damage color; this repaints it.
 */
public class HitColorMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   /** Vanilla's damage tint: red at 70% strength. The alpha is how strong the tint is. */
   private static final int VANILLA_COLOR = 0xB2FF0000;
   private static final ColorProperty color = Property.color(0xB200A2FF);
   private static final int SIZE = 16;
   private static final int DAMAGE_ROWS = 8;
   private static int applied = VANILLA_COLOR;

   public HitColorMod() {
      super((new ModSpec("Hit Color", "hitcolor")).description("Change the color entities flash when they're hurt").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         color.named("Color").description("Damage flash color; its opacity is how strong the flash is"));
   }

   /** Repaints the damage tint if it differs from what's on the texture. */
   private static void apply(int argb) {
      if (argb == applied || VexClient.client.gameRenderer == null) {
         return;
      }
      DynamicTexture texture = ((OverlayTextureAccessor)VexClient.client.gameRenderer.overlayTexture()).vex$getTexture();
      NativeImage pixels = texture.getPixels();
      if (pixels == null) {
         return;
      }
      for (int y = 0; y < DAMAGE_ROWS; ++y) {
         for (int x = 0; x < SIZE; ++x) {
            pixels.setPixel(x, y, argb);
         }
      }
      texture.upload();
      applied = argb;
   }

   public void tick() {
      apply(color.value);
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      VexClient.client.execute(() -> apply(e ? color.value : VANILLA_COLOR));
   }
}
