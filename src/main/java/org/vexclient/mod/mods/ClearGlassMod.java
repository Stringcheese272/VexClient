package org.vexclient.mod.mods;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.features.mixins.render.SpriteContentsAccessor;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Takes the white notches off glass and stained glass, leaving just the edge. The glass pixels are
 * rewritten in place in the block texture, so switching it is instant: no resource reload.
 */
public class ClearGlassMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
   private static List<TextureAtlasSprite> sprites;
   /** Whether the glass in the current block texture is cleared. */
   private static boolean applied;
   private static boolean warned;
   private static int checkTicks;

   public ClearGlassMod() {
      super((new ModSpec("Clear Glass", "clearglass")).description("Removes the white notches from glass").version("v0.4.0").tags("Visuals"),
         enabled.named("Enabled"));
   }

   private static TextureAtlas atlas() {
      AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
      return texture instanceof TextureAtlas atlas ? atlas : null;
   }

   private static List<TextureAtlasSprite> findSprites(TextureAtlas atlas) {
      List<TextureAtlasSprite> found = new ArrayList<>();
      found.add(atlas.getSprite(Identifier.withDefaultNamespace("block/glass")));
      for (String color : COLORS) {
         found.add(atlas.getSprite(Identifier.withDefaultNamespace("block/" + color + "_stained_glass")));
      }
      return found;
   }

   /** Called every tick (from VexClient), on or off, so the glass also comes back when it's turned off. */
   public static void update() {
      if (checkTicks-- > 0 || Minecraft.getInstance().level == null) {
         return;
      }
      checkTicks = 5;
      TextureAtlas atlas = atlas();
      if (atlas == null) {
         return;
      }
      List<TextureAtlasSprite> now;
      try {
         now = findSprites(atlas);
      } catch (RuntimeException e) {
         return;
      }
      if (sprites == null || sprites.get(0) != now.get(0)) {
         // New block texture (resource reload): it starts out with the normal glass.
         sprites = now;
         applied = false;
      }
      boolean want = enabled.value;
      if (want == applied) {
         return;
      }
      try {
         for (int i = 0; i < sprites.size(); ++i) {
            write(atlas, sprites.get(i), want, i == 0);
         }
         applied = want;
      } catch (Throwable t) {
         applied = want;
         if (!warned) {
            warned = true;
            VexClient.LOGGER.warn("Clear Glass couldn't change the glass texture", t);
         }
      }
   }

   /** Writes one glass sprite into the block texture at every mip level: cleared, or as normal. */
   private static void write(TextureAtlas atlas, TextureAtlasSprite sprite, boolean clear, boolean plain) {
      NativeImage[] mips = ((SpriteContentsAccessor)(Object)sprite.contents()).vex$mips();
      if (mips == null) {
         return;
      }
      int atlasW = atlas.getTexture().getWidth(0), atlasH = atlas.getTexture().getHeight(0);
      // The sprite's spot from its UVs: getX/getY include the padding around it.
      int x0 = Math.round(sprite.getU0() * atlasW), y0 = Math.round(sprite.getV0() * atlasH);
      for (int level = 0; level < mips.length; ++level) {
         NativeImage source = mips[level];
         if (source == null) {
            continue;
         }
         if (!clear) {
            upload(atlas, source, level, x0 >> level, y0 >> level);
            continue;
         }
         int w = source.getWidth(), h = source.getHeight();
         try (NativeImage image = new NativeImage(w, h, false)) {
            image.copyFrom(source);
            removeNotches(image, w, h, plain);
            upload(atlas, image, level, x0 >> level, y0 >> level);
         }
      }
   }

   private static void upload(TextureAtlas atlas, NativeImage image, int level, int x, int y) {
      com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(atlas.getTexture(), image, level, 0, x, y, image.getWidth(), image.getHeight(), 0, 0);
   }

   /** Keeps the outer edge; plain glass is clear inside, stained glass is filled with its own tint. */
   private static void removeNotches(NativeImage image, int w, int h, boolean plain) {
      int fill = 0;
      if (!plain) {
         Map<Integer, Integer> counts = new HashMap<>();
         int best = 0;
         for (int y = 1; y < h - 1; ++y) {
            for (int x = 1; x < w - 1; ++x) {
               int pixel = image.getPixel(x, y);
               int n = counts.merge(pixel, 1, Integer::sum);
               if (n > best) {
                  best = n;
                  fill = pixel;
               }
            }
         }
      }
      for (int y = 1; y < h - 1; ++y) {
         for (int x = 1; x < w - 1; ++x) {
            image.setPixel(x, y, fill);
         }
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      checkTicks = 0;
   }
}
