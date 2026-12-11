package org.vexclient.impl.features;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.vexclient.impl.features.mixins.render.SpriteContentsAccessor;
import org.vexclient.mod.mods.PvpVisualsMod;

/**
 * PvP Visuals' Low fire squashes the fire textures as the game loads them. Changing Low fire or the
 * fire height reloads resources once, a second after it settles.
 */
public final class TextureTweaks {
   /** The fire height the textures in use were loaded with (100 = normal). */
   private static int loadedFire = 100;
   private static String lastWanted = "";
   private static int waitTicks;
   private static volatile boolean reloading;

   private TextureTweaks() {
   }

   /** A sprite was just loaded: squash it if it's fire. */
   public static void loaded(SpriteContents contents) {
      String path = contents.name().getPath();
      if (!contents.name().getNamespace().equals("minecraft")) {
         return;
      }
      if (!path.equals("block/fire_0") && !path.equals("block/fire_1") && !path.equals("block/soul_fire_0") && !path.equals("block/soul_fire_1")) {
         return;
      }
      NativeImage image = ((SpriteContentsAccessor)(Object)contents).vex$original();
      if (image == null) {
         return;
      }
      int fw = contents.width(), fh = contents.height();
      loadedFire = PvpVisualsMod.fireTexturePercent();
      if (loadedFire < 100) {
         for (int fy = 0; fy + fh <= image.getHeight(); fy += fh) {
            for (int fx = 0; fx + fw <= image.getWidth(); fx += fw) {
               squash(image, fx, fy, fw, fh, loadedFire / 100.0F);
            }
         }
      }
   }

   /** Low fire: squashes the whole flame into the bottom part of the frame, so it keeps its shape. */
   private static void squash(NativeImage image, int fx, int fy, int fw, int fh, float keep) {
      int[] frame = new int[fw * fh];
      for (int y = 0; y < fh; ++y) {
         for (int x = 0; x < fw; ++x) {
            frame[y * fw + x] = image.getPixel(fx + x, fy + y);
         }
      }
      int top = Math.round(fh * (1.0F - keep));
      for (int y = 0; y < fh; ++y) {
         int from = y < top ? -1 : Math.min(fh - 1, (int)((y - top) / keep));
         for (int x = 0; x < fw; ++x) {
            image.setPixel(fx + x, fy + y, from < 0 ? 0 : frame[from * fw + x]);
         }
      }
   }

   /** Every tick: when a setting no longer matches the loaded textures, reload them (once it settles). */
   public static void update() {
      boolean changed = PvpVisualsMod.fireTexturePercent() != loadedFire;
      String wanted = String.valueOf(PvpVisualsMod.fireTexturePercent());
      if (!wanted.equals(lastWanted)) {
         // Still changing (a slider being dragged): wait for it to settle.
         lastWanted = wanted;
         waitTicks = 0;
      }
      if (!changed || reloading) {
         waitTicks = 0;
         return;
      }
      if (++waitTicks < 20) {
         return;
      }
      waitTicks = 0;
      reloading = true;
      // Assume it'll load with the current setting, so a failed reload doesn't loop.
      loadedFire = PvpVisualsMod.fireTexturePercent();
      Minecraft.getInstance().reloadResourcePacks().whenComplete((v, t) -> reloading = false);
   }
}
