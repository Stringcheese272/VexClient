package org.vexclient.mod.mods;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.InputStream;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Recolors the enchantment glint. Minecraft draws the glint by scrolling two textures over enchanted
 * items and armor; this swaps them for copies tinted with the chosen color, keeping each pixel's
 * brightness so the shimmer looks the same.
 */
public class GlintColorMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ColorProperty color = Property.color(0xFF00A2FF);
   private static final Identifier[] GLINTS = {
      Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png"),
      Identifier.withDefaultNamespace("textures/misc/enchanted_glint_armor.png")
   };
   private static int applied;
   private static boolean active;

   public GlintColorMod() {
      super((new ModSpec("Glint Color", "glintcolor")).description("Change the color of the enchantment glint").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         color.named("Color").description("Glint color; its opacity is how bright the glint is"));
   }

   public void tick() {
      if (enabled.value && (!active || applied != color.value || !isOurs())) {
         apply(color.value);
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      VexClient.client.execute(() -> {
         if (e) {
            apply(color.value);
         } else {
            restore();
         }
      });
   }

   /** False after a resource reload put vanilla's glint textures back. */
   private static boolean isOurs() {
      TextureManager textures = VexClient.client.getTextureManager();
      for (Identifier id : GLINTS) {
         if (!(textures.getTexture(id) instanceof GlintTexture)) {
            return false;
         }
      }
      return true;
   }

   private static void apply(int argb) {
      if (VexClient.client.getTextureManager() == null) {
         return;
      }
      float strength = (argb >>> 24) / 255.0F;
      int r = argb >> 16 & 255;
      int g = argb >> 8 & 255;
      int b = argb & 255;
      for (Identifier id : GLINTS) {
         try (InputStream in = VexClient.client.getResourceManager().getResourceOrThrow(id).open()) {
            NativeImage image = NativeImage.read(in);
            for (int y = 0; y < image.getHeight(); ++y) {
               for (int x = 0; x < image.getWidth(); ++x) {
                  int pixel = image.getPixel(x, y);
                  int a = pixel >>> 24;
                  float brightness = Math.max(pixel >> 16 & 255, Math.max(pixel >> 8 & 255, pixel & 255)) / 255.0F * strength;
                  image.setPixel(x, y, a << 24 | (int)(r * brightness) << 16 | (int)(g * brightness) << 8 | (int)(b * brightness));
               }
            }
            VexClient.client.getTextureManager().register(id, new GlintTexture(id, image));
         } catch (Exception e) {
            VexClient.LOGGER.error("Couldn't recolor the enchantment glint {}", id, e);
            return;
         }
      }
      applied = argb;
      active = true;
   }

   /** Drops the tinted copies; Minecraft reloads its own glint textures the next time they're drawn. */
   private static void restore() {
      if (!active) {
         return;
      }
      for (Identifier id : GLINTS) {
         VexClient.client.getTextureManager().release(id);
      }
      active = false;
   }

   private static final class GlintTexture extends DynamicTexture {
      GlintTexture(Identifier id, NativeImage image) {
         super(id::toString, image);
         // The glint scrolls and wraps around, and vanilla samples it smoothly.
         this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
      }
   }
}
