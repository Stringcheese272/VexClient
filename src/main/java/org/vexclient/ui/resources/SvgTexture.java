package org.vexclient.ui.resources;

import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGUniverse;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

public class SvgTexture {
   private static final Set<IdentifierRef> svgCache = new HashSet<>();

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

   /** An icon for a box of this size in menu units, baked at the screen's real resolution. */
   public static IdentifierRef getSharpSvg(IdentifierRef svgImage, int width, int height) {
      float d = Density.bake();
      return getSvg(svgImage, Math.max(1, Math.round(width * d)), Math.max(1, Math.round(height * d)));
   }

   public static IdentifierRef getSvg(IdentifierRef svgImage, int width, int height) {
      IdentifierRef output = IdentifierRef.of(svgImage.toString().replaceAll("\\.svg$", width + "_" + height + ".png"));
      if (svgCache.contains(output)) {
         return output;
      }
      try (InputStream svgStream = Providers.vex.getClient().getResource(svgImage)) {
         return getSvg(svgStream, output, width, height);
      } catch (Exception e) {
         e.printStackTrace();
         return null;
      }
   }
}
