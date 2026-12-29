package org.vexclient.impl.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.platform.IconSet;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.IoSupplier;
import org.vexclient.config.Config;
import org.vexclient.core.VexClient;

/** The Vex window icon, as the PNGs Minecraft 26.3 hands to SDL. */
public final class WindowIcon {
   private static final String ICON = "/assets/vexclient/icon.png";
   private static final String ICON_LEGACY = "/assets/vexclient/textures/logo/logo_legacy.png";
   private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

   /** Whether the icon now on the window is the Vex (null until Minecraft first sets it). */
   private static Boolean showingVex;
   /** Whether the Vex on the window is the original logo ("Legacy logo"). */
   private static boolean showingLegacy;

   private WindowIcon() {
   }

   /**
    * Sets the window icon again after the "VexClient window icon" setting changes. Minecraft only
    * sets it once at startup, so ask it to set its icon again; {@link #icons} then picks which one.
    */
   public static void update() {
      if (showingVex == null || showingVex == Config.vexWindowIcon.value && (!showingVex || showingLegacy == Config.legacyLogo.value)) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      try {
         mc.getWindow().setIcon(mc.getVanillaPackResources().fullResources(), SharedConstants.getCurrentVersion().stable() ? IconSet.RELEASE : IconSet.SNAPSHOT);
      } catch (Exception e) {
         VexClient.LOGGER.error("Couldn't change the window icon", e);
         showingVex = Config.vexWindowIcon.value;
      }
   }

   /** The icon at each size, or null to keep Minecraft's. */
   public static List<IoSupplier<InputStream>> icons() {
      showingVex = Config.vexWindowIcon.value;
      showingLegacy = Config.legacyLogo.value;
      if (!Config.vexWindowIcon.value) {
         return null;
      }
      try (InputStream in = WindowIcon.class.getResourceAsStream(Config.legacyLogo.value ? ICON_LEGACY : ICON)) {
         if (in == null) {
            return null;
         }
         BufferedImage source = squareCrop(ImageIO.read(in));
         List<IoSupplier<InputStream>> icons = new ArrayList<>();
         for (int size : SIZES) {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(scale(source, size), "png", png);
            byte[] bytes = png.toByteArray();
            icons.add(() -> new ByteArrayInputStream(bytes));
         }
         return icons;
      } catch (Exception e) {
         VexClient.LOGGER.error("Couldn't load the VexClient window icon", e);
         return null;
      }
   }

   /** Trims the transparent border and centres the Vex on a square canvas. */
   private static BufferedImage squareCrop(BufferedImage image) {
      int minX = image.getWidth(), minY = image.getHeight(), maxX = -1, maxY = -1;
      for (int y = 0; y < image.getHeight(); ++y) {
         for (int x = 0; x < image.getWidth(); ++x) {
            if ((image.getRGB(x, y) >>> 24) > 16) {
               minX = Math.min(minX, x);
               minY = Math.min(minY, y);
               maxX = Math.max(maxX, x);
               maxY = Math.max(maxY, y);
            }
         }
      }
      if (maxX < 0) {
         return image;
      }
      int w = maxX - minX + 1;
      int h = maxY - minY + 1;
      int side = Math.max(w, h);
      BufferedImage square = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = square.createGraphics();
      g.drawImage(image.getSubimage(minX, minY, w, h), (side - w) / 2, (side - h) / 2, null);
      g.dispose();
      return square;
   }

   private static BufferedImage scale(BufferedImage image, int size) {
      BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.drawImage(image, 0, 0, size, size, null);
      g.dispose();
      return out;
   }
}
