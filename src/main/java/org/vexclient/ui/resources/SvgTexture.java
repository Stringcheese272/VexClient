package org.vexclient.ui.resources;

import com.kitfox.svg.SVGDiagram;
import com.kitfox.svg.SVGUniverse;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

public class SvgTexture {
   private static List<IdentifierRef> svgCache = new ArrayList();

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

   public static IdentifierRef getSvg(InputStream stream, IdentifierRef output, int width, int height) {
      if (svgCache.contains(output)) {
         return output;
      } else {
         try {
            BufferedImage image = renderSvg(stream, width, height);
            Providers.vex.registerBufferedImageTexture(output, image);
            svgCache.add(output);
            return output;
         } catch (Exception e) {
            e.printStackTrace();
            return null;
         }
      }
   }

   public static IdentifierRef getSvg(IdentifierRef svgImage, int width, int height) {
      String var10000 = svgImage.toString();
      String var10002 = width + "_" + height;
      IdentifierRef output = IdentifierRef.of(var10000.replaceAll("\\.svg$", var10002.toString() + ".png"));
      if (svgCache.contains(output)) {
         return output;
      } else {
         try {
            InputStream svgStream = Providers.vex.getClient().getResource(svgImage);

            IdentifierRef var5;
            try {
               var5 = getSvg(svgStream, output, width, height);
            } catch (Throwable var8) {
               if (svgStream != null) {
                  try {
                     svgStream.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (svgStream != null) {
               svgStream.close();
            }

            return var5;
         } catch (Exception e) {
            e.printStackTrace();
            return null;
         }
      }
   }
}
