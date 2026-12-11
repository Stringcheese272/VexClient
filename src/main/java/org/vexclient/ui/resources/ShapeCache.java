package org.vexclient.ui.resources;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

/**
 * Rounded rectangles as nine-slice textures: one small texture per corner radius and border
 * thickness, whose corners are drawn as they are and whose straight middle is stretched to any size.
 * So resizing or dragging a panel never bakes a new texture: it reuses the same one every frame.
 */
public final class ShapeCache {
   private static final int DETAIL = 6;
   private static final int MAX_ENTRIES = 96;

   private static final LinkedHashMap<String, Slices> CACHE = new LinkedHashMap<>(64, 0.75F, true);
   /** Evicted textures, freed on the next client tick (after the frame that may still draw them). */
   private static final Deque<IdentifierRef> PENDING_RELEASE = new ArrayDeque<>();
   private static IdentifierRef square;
   private static long serial;

   private ShapeCache() {
   }

   /**
    * A rounded rectangle texture of size x size menu units, whose outer `corner` units on each side are
    * the corners and edges, and whose middle is straight (so it can be stretched).
    */
   public record Slices(IdentifierRef id, int corner, int size) {
   }

   /**
    * The nine-slice for a rounded rectangle (thickness 0) or a rounded border, or null if there's
    * nothing to round. The radius and thickness must already be clamped to half the box's size.
    */
   public static Slices rounded(int radius, int thickness) {
      radius = Math.max(0, radius);
      thickness = Math.max(0, thickness);
      if (radius == 0 && thickness == 0) {
         return null;
      }
      float factor = Math.min((float)DETAIL, Density.bake());
      String key = radius + "x" + thickness + "@" + factor;
      Slices cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }
      int corner = Math.max(1, Math.max(radius, thickness));
      // Two straight units in the middle to stretch.
      int size = corner * 2 + 2;
      String shape;
      if (thickness == 0) {
         shape = String.format(Locale.ROOT, "<rect width='%d' height='%d' rx='%d' ry='%d' fill='white'/>", size, size, radius, radius);
      } else {
         float inset = thickness / 2.0F;
         float inner = Math.max(0.0F, radius - inset);
         shape = String.format(Locale.ROOT,
            "<rect x='%.1f' y='%.1f' width='%.1f' height='%.1f' rx='%.1f' ry='%.1f' fill='none' stroke='white' stroke-width='%d'/>",
            inset, inset, size - (float)thickness, size - (float)thickness, inner, inner, thickness);
      }
      int pixels = Math.max(1, Math.round(size * factor));
      IdentifierRef id = IdentifierRef.ofVex("textures/gui/tmp_rect/mask_" + serial++);
      IdentifierRef baked = SvgTexture.bake(new ByteArrayInputStream(svg(shape, size, size).getBytes(StandardCharsets.UTF_8)), id, pixels, pixels);
      if (baked == null) {
         return null;
      }
      Slices slices = new Slices(baked, corner, size);
      CACHE.put(key, slices);
      trim();
      return slices;
   }

   public static void tick() {
      if (Providers.vex == null) {
         return;
      }
      IdentifierRef id;
      while ((id = PENDING_RELEASE.poll()) != null) {
         Providers.vex.releaseTexture(id);
      }
      SvgTexture.tick();
   }

   public static IdentifierRef square() {
      if (square == null) {
         String shape = "<rect width='1' height='1' fill='white'/>";
         square = SvgTexture.bake(
            new ByteArrayInputStream(svg(shape, 1, 1).getBytes(StandardCharsets.UTF_8)),
            IdentifierRef.ofVex("textures/gui/tmp_rect/mask_" + serial++),
            1, 1);
      }
      return square;
   }

   private static String svg(String shape, int width, int height) {
      return String.format(Locale.ROOT, "<svg xmlns='http://www.w3.org/2000/svg' width='%d' height='%d'>%s</svg>", width, height, shape);
   }

   private static void trim() {
      Iterator<Map.Entry<String, Slices>> iterator = CACHE.entrySet().iterator();
      while (iterator.hasNext() && CACHE.size() > MAX_ENTRIES) {
         PENDING_RELEASE.add(iterator.next().getValue().id());
         iterator.remove();
      }
   }
}
