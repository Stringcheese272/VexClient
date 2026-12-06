package org.vexclient.ui.resources;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

public final class ShapeCache {
   private static final int STEP = 2;
   private static final int DETAIL = 6;
   private static final int MAX_EDGE = 2048;
   private static final long MAX_BYTES = 160L * 1024L * 1024L;
   private static final int MAX_ENTRIES = 192;

   private static final LinkedHashMap<String, Entry> CACHE = new LinkedHashMap<>(128, 0.75F, true);
   private static final Deque<IdentifierRef> PENDING_RELEASE = new ArrayDeque<>();
   private static IdentifierRef square;
   private static long bytes;
   private static long serial;

   private ShapeCache() {
   }

   private static final class Entry {
      final IdentifierRef id;
      final long bytes;

      Entry(IdentifierRef id, int width, int height) {
         this.id = id;
         this.bytes = 4L * width * height;
      }
   }

   public static IdentifierRef roundedRect(int width, int height, int radius, int thickness) {
      width = snap(width);
      height = snap(height);
      if (width < 1 || height < 1) {
         return null;
      }
      int limit = Math.min(width, height) / 2;
      radius = Math.min(Math.max(0, radius), limit);
      thickness = Math.min(Math.max(0, thickness), limit);
      if (radius == 0 && thickness == 0) {
         return null;
      }
      thickness = thickness == 0 ? 0 : Math.max(1, thickness);

      String key = width + "x" + height + "x" + radius + "x" + thickness;
      final int w = width, h = height, r = radius, t = thickness;
      // The SVG is only written when the shape isn't baked yet: building it every frame was a real cost.
      return bake(key, () -> {
         String shape;
         if (t == 0) {
            shape = String.format(Locale.ROOT, "<rect width='%d' height='%d' rx='%d' ry='%d' fill='white'/>", w, h, r, r);
         } else {
            float inset = (float)t / 2.0F;
            float inner = Math.max(0.0F, (float)r - inset);
            shape = String.format(
               Locale.ROOT,
               "<rect x='%.1f' y='%.1f' width='%.1f' height='%.1f' rx='%.1f' ry='%.1f' fill='none' stroke='white' stroke-width='%d'/>",
               inset, inset, (float)w - (float)t, (float)h - (float)t, inner, inner, t);
         }
         return svg(shape, w, h);
      }, width, height);
   }

   public static IdentifierRef topRoundedRect(int width, int height, int radius) {
      width = snap(width);
      height = snap(height);
      if (width < 1 || height < 1) {
         return null;
      }
      int limit = Math.min(width, height) / 2;
      radius = Math.min(Math.max(0, radius), limit);
      if (radius == 0) {
         return null;
      }
      String key = "top:" + width + "x" + height + "x" + radius;
      final int w = width, h = height, r = radius;
      return bake(key, () -> svg(String.format(
         Locale.ROOT,
         "<path d='M %d 0 L %d 0 Q %d 0 %d %d L %d %d L 0 %d L 0 %d Q 0 0 %d 0 Z' fill='white'/>",
         r, w - r, w, w, r, w, h, h, r, r), w, h), width, height);
   }

   public static void tick() {
      if (Providers.vex == null) {
         return;
      }
      IdentifierRef id;
      while ((id = PENDING_RELEASE.poll()) != null) {
         Providers.vex.releaseTexture(id);
      }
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

   private static IdentifierRef bake(String key, Supplier<String> svg, int width, int height) {
      // Drawn at the screen's real pixel density (smoothly filtered when drawn), so edges are
      // anti-aliased 1:1 instead of being a 4x image squashed with nearest-pixel sampling.
      float factor = Math.min(Math.min((float)DETAIL, Density.bake()), (float)MAX_EDGE / (float)Math.max(width, height));
      key = key + "@" + factor;
      Entry cached = CACHE.get(key);
      if (cached != null) {
         return cached.id;
      }

      int bakeWidth = Math.max(1, Math.round((float)width * factor));
      int bakeHeight = Math.max(1, Math.round((float)height * factor));

      IdentifierRef id = IdentifierRef.ofVex("textures/gui/tmp_rect/mask_" + serial++);
      InputStream stream = new ByteArrayInputStream(svg.get().getBytes(StandardCharsets.UTF_8));
      IdentifierRef baked = SvgTexture.bake(stream, id, bakeWidth, bakeHeight);
      if (baked == null) {
         return null;
      }

      Entry entry = new Entry(baked, bakeWidth, bakeHeight);
      CACHE.put(key, entry);
      bytes += entry.bytes;
      trim();
      return entry.id;
   }

   private static void trim() {
      Iterator<Map.Entry<String, Entry>> iterator = CACHE.entrySet().iterator();
      while (iterator.hasNext() && (CACHE.size() > MAX_ENTRIES || bytes > MAX_BYTES)) {
         Map.Entry<String, Entry> eldest = iterator.next();
         if (CACHE.size() <= 1) {
            break;
         }
         bytes -= eldest.getValue().bytes;
         PENDING_RELEASE.add(eldest.getValue().id);
         iterator.remove();
      }
   }

   private static int snap(int value) {
      if (value <= 0) {
         return 0;
      }
      return Math.max(STEP, (value + STEP / 2) / STEP * STEP);
   }
}
