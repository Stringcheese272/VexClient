package org.vexclient.ui.resources;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.render.TextRef;

public class Fonts {
   public static final IdentifierRef INTER = IdentifierRef.ofVex("inter");
   public static final IdentifierRef INTER_BOLD = IdentifierRef.ofVex("inter_bold");
   public static final IdentifierRef DEFAULT = IdentifierRef.ofVanilla("default");
   /** Names shown in font menus, in the order of the font numbers saved in settings. */
   public static final String[] NAMES = {"Minecraft", "Inter", "Inter bold", "Poppins", "Poppins bold", "Barlow", "Barlow bold", "Chakra Petch", "Chakra Petch bold"};
   /** The font for each number: 0 is Minecraft's own, then each family's regular and bold. */
   private static final IdentifierRef[] FONTS = {
      DEFAULT, INTER, INTER_BOLD,
      IdentifierRef.ofVex("poppins"), IdentifierRef.ofVex("poppins_bold"),
      IdentifierRef.ofVex("barlow"), IdentifierRef.ofVex("barlow_bold"),
      IdentifierRef.ofVex("chakra_petch"), IdentifierRef.ofVex("chakra_petch_bold")
   };

   public static IdentifierRef getFont(int font) {
      return font >= 0 && font < FONTS.length ? FONTS[font] : INTER_BOLD;
   }

   /** Whether this font number is the bold cut of a family (its regular cut is the number before it). */
   public static boolean isBold(int font) {
      return font >= 2 && font % 2 == 0;
   }

   public static TextRef setFont(String text, IdentifierRef font) {
      return TextRef.literal(text).withFont(font);
   }

   public static TextRef setFont(String text, int font) {
      return TextRef.literal(text).withFont(getFont(font));
   }

   public static int getWidth(String text, int font) {
      int w = 0;

      for(String line : text.split("\n")) {
         w = Math.max(w, setFont(line, font).getWidth());
      }

      if (font == 0) {
         w *= 2;
      }

      return w;
   }

   public static int getHeight() {
      return 18;
   }

   public static String ellipsize(String text, int font, float scale, int maxWidth) {
      if ((float)getWidth(text, font) * scale <= (float)maxWidth) {
         return text;
      } else {
         String ellipsis = "…";

         int end;
         for(end = text.length(); end > 0; --end) {
            String var10000 = text.substring(0, end).stripTrailing();
            if (!((float)getWidth(var10000 + ellipsis, font) * scale > (float)maxWidth)) {
               break;
            }
         }

         String var6 = text.substring(0, end).stripTrailing();
         return var6 + ellipsis;
      }
   }

   public static int centerX(int w, String text, int font) {
      return (w - getWidth(text, font)) / 2;
   }

   public static int centerY(int h) {
      return (h - 18) / 2;
   }
}
