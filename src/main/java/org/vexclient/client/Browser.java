package org.vexclient.client;

import java.util.Locale;
import org.vexclient.common.provider.Providers;

/** Opens a web page in the computer's browser. */
public final class Browser {
   private Browser() {
   }

   public static void open(String url) {
      if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) {
         return;
      }
      String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      try {
         if (os.contains("win")) {
            new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
         } else if (os.contains("mac")) {
            new ProcessBuilder("open", url).start();
         } else {
            new ProcessBuilder("xdg-open", url).start();
         }
      } catch (Exception e) {
         Providers.vex.logError("Couldn't open " + url, e);
      }
   }
}
