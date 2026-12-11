package org.vexclient.ui.resources;

import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGUniverse;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

public class SvgTexture {
   private static final Set<IdentifierRef> svgCache = new HashSet<>();
   /** How many icon sizes stay baked. Icons drawn at a changing size (animations) would otherwise pile up. */
   private static final int MAX_BAKED = 384;
   /** Evicted textures, freed on the next client tick (after the frame that may still draw them). */
   private static final java.util.Deque<IdentifierRef> PENDING_RELEASE = new java.util.ArrayDeque<>();
   /**
    * Icon + size -> its baked texture, so drawing a known icon costs one lookup instead of a regex and a
    * new id. Least recently drawn first; the oldest are freed once there are too many.
    */
   private static final Map<String, IdentifierRef> BAKED = new java.util.LinkedHashMap<>(256, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, IdentifierRef> eldest) {
         if (this.size() <= MAX_BAKED) {
            return false;
         }
         IdentifierRef texture = eldest.getValue();
         if (texture != FAILED) {
            svgCache.remove(texture);
            PENDING_RELEASE.add(texture);
         }
         return true;
      }
   };
   /** Stands for an icon that failed to load, so it isn't retried (and logged) every frame. */
   private static final IdentifierRef FAILED = IdentifierRef.ofVex("textures/gui/missing_svg");

   private static BufferedImage renderSvg(InputStream svgStream, int width, int height) throws Exception {
      SVGUniverse universe = new SVGUniverse();
      URI uri = universe.loadSVG(svgStream, "tempSvg");
      SVGDiagram diagram = universe.getDiagram(uri);
      float svgWidth = diagram.getWidth();
      float svgHeight = diagram.getHeight();
      float scaleX = (float)width / svgWidth;
      float scaleY = (float)height / svgHeight;
      BufferedImage image = new BufferedImage(width, height, 2);
      Graphics2D g = image.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.scale((double)scaleX, (double)scaleY);
      diagram.render(g);
      g.dispose();
      return image;
   }

   public static IdentifierRef bake(InputStream stream, IdentifierRef output, int width, int height) {
      try (InputStream in = stream) {
         BufferedImage image = renderSvg(in, width, height);
         Providers.vex.registerBufferedImageTexture(output, image);
         return output;
      } catch (Exception e) {
         e.printStackTrace();
         return null;
      }
   }

   public static IdentifierRef getSvg(InputStream stream, IdentifierRef output, int width, int height) {
      if (svgCache.contains(output)) {
         return output;
      }
      IdentifierRef baked = bake(stream, output, width, height);
      if (baked != null) {
         svgCache.add(baked);
      }
      return baked;
   }

   /** Frees icons that fell out of the cache. Called every client tick (from ShapeCache.tick). */
   public static void tick() {
      IdentifierRef id;
      while ((id = PENDING_RELEASE.poll()) != null) {
         if (!BAKED.containsValue(id)) {
            Providers.vex.releaseTexture(id);
         }
      }
   }

   /** An icon for a box of this size in menu units, baked at the screen's real resolution. */
   public static IdentifierRef getSharpSvg(IdentifierRef svgImage, int width, int height) {
      float d = Density.bake();
      return getSvg(svgImage, Math.max(1, Math.round(width * d)), Math.max(1, Math.round(height * d)));
   }

   public static IdentifierRef getSvg(IdentifierRef svgImage, int width, int height) {
      String key = svgImage.toString() + '@' + width + 'x' + height;
      IdentifierRef known = BAKED.get(key);
      if (known != null) {
         return known == FAILED ? null : known;
      }
      IdentifierRef output = IdentifierRef.of(svgImage.toString().replaceAll("\\.svg$", width + "_" + height + ".png"));
      IdentifierRef result;
      try (InputStream svgStream = Providers.vex.getClient().getResource(svgImage)) {
         result = getSvg(svgStream, output, width, height);
      } catch (Exception e) {
         e.printStackTrace();
         result = null;
      }
      BAKED.put(key, result == null ? FAILED : result);
      return result;
   }
}
