package org.vexclient.ui.resources;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

/**
 * Menu text drawn at the screen's real resolution, the way a browser draws it.
 *
 * Minecraft draws TTF text from glyph images made at a few fixed resolutions, then scales each letter
 * to the screen. That never lands exactly on screen pixels, so small text comes out thin, soft and
 * unevenly spaced. Here a whole label is rendered once by Java's font renderer at exactly the pixel
 * size it's shown at, cached as a texture, and drawn 1:1 on whole pixels.
 *
 * Text that keeps changing (a moving coordinate readout, a menu mid-animation) isn't baked: a label
 * has to be asked for at the same size in two client ticks before it's rendered, and the old glyph
 * path draws it until then.
 */
public final class TextBaker {
   /** Font units per em, as in the font definitions (font/*.json "size"). */
   private static final float EM = 18.0F;
   private static final int PAD = 2;
   private static final int MAX_ENTRIES = 1500;
   private static final long MAX_BYTES = 48L * 1024L * 1024L;
   private static final int BAKES_PER_TICK = 48;

   public record Baked(IdentifierRef id, int width, int height, int padLeft, int baseline, long bytes) {
   }

   private record Key(String text, int font, int ppu100) {
   }

   private static final LinkedHashMap<Key, Baked> CACHE = new LinkedHashMap<>(256, 0.75F, true);
   /** Labels asked for, and the tick they were first asked for at that size. */
   private static final Map<Key, Integer> SEEN = new HashMap<>();
   private static final Map<Integer, Font> FONTS = new HashMap<>();
   private static final Deque<IdentifierRef> PENDING_RELEASE = new ArrayDeque<>();
   private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
   private static long bytes;
   private static long serial;
   private static int tick;
   private static int bakedThisTick;
   private static boolean broken;

   private TextBaker() {
   }

   /** Called every client tick. */
   public static void tick() {
      ++tick;
      bakedThisTick = 0;
      if (SEEN.size() > 4096) {
         SEEN.clear();
      }
      IdentifierRef id;
      while ((id = PENDING_RELEASE.poll()) != null) {
         Providers.vex.releaseTexture(id);
      }
   }

   /**
    * The label as a texture for this font (a Vex font number, not 0) at this many screen pixels per
    * font unit, or null to draw it the usual way for now.
    */
   public static Baked get(String text, int font, float pixelsPerUnit) {
      if (broken || text.isEmpty() || font <= 0 || !(pixelsPerUnit > 0.3F) || pixelsPerUnit > 12.0F) {
         return null;
      }
      Key key = new Key(text, font, Math.round(pixelsPerUnit * 100.0F));
      Baked cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }
      Integer firstSeen = SEEN.putIfAbsent(key, tick);
      if (firstSeen == null || firstSeen == tick || bakedThisTick >= BAKES_PER_TICK) {
         return null;
      }
      ++bakedThisTick;
      SEEN.remove(key);
      Baked baked = bake(key);
      if (baked != null) {
         CACHE.put(key, baked);
         bytes += baked.bytes;
         trim();
      }
      return baked;
   }

   private static Baked bake(Key key) {
      Font awt = font(key.font);
      if (awt == null || awt.canDisplayUpTo(key.text) != -1) {
         return null; // a character the font doesn't have: Minecraft's fallback handles those
      }
      try {
         float ppu = (float)key.ppu100 / 100.0F;
         Font sized = awt.deriveFont(EM * ppu);
         TextLayout layout = new TextLayout(key.text, sized, FRC);
         Rectangle2D bounds = layout.getBounds();
         // The image starts at the pen position minus the padding (and any overhang to the left).
         int left = PAD + (int)Math.ceil(Math.max(0.0, -bounds.getX()));
         int ascent = (int)Math.ceil(Math.max(layout.getAscent(), -bounds.getY())) + PAD;
         int descent = (int)Math.ceil(Math.max(layout.getDescent(), bounds.getMaxY())) + PAD;
         int width = left + (int)Math.ceil(Math.max(layout.getAdvance(), bounds.getMaxX())) + PAD;
         int height = ascent + descent;
         if (width <= 0 || height <= 0 || (long)width * height > 4_000_000L) {
            return null;
         }
         BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
         Graphics2D g = image.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
         g.setColor(java.awt.Color.WHITE);
         layout.draw(g, (float)left, (float)ascent);
         g.dispose();
         IdentifierRef id = IdentifierRef.ofVex("textures/gui/tmp_text/t_" + serial++);
         Providers.vex.registerBufferedImageTexture(id, image);
         return new Baked(id, width, height, left, ascent, 4L * width * height);
      } catch (Throwable t) {
         t.printStackTrace();
         return null;
      }
   }

   private static Font font(int font) {
      if (FONTS.containsKey(font)) {
         return FONTS.get(font);
      }
      Font loaded = null;
      String base = Fonts.baseName(font);
      if (base != null) {
         try (InputStream in = Providers.vex.getClient().getResource(IdentifierRef.ofVex("font/" + base + ".ttf"))) {
            if (in != null) {
               loaded = Font.createFont(Font.TRUETYPE_FONT, in);
            }
         } catch (Throwable t) {
            // Java's font support missing (very unusual): fall back to Minecraft's text for good.
            t.printStackTrace();
            broken = t instanceof Error;
         }
      }
      FONTS.put(font, loaded);
      return loaded;
   }

   private static void trim() {
      Iterator<Map.Entry<Key, Baked>> iterator = CACHE.entrySet().iterator();
      while (iterator.hasNext() && (CACHE.size() > MAX_ENTRIES || bytes > MAX_BYTES)) {
         Baked eldest = iterator.next().getValue();
         bytes -= eldest.bytes;
         PENDING_RELEASE.add(eldest.id);
         iterator.remove();
      }
   }
}
