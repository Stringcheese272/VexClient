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

   /** Resource names of the fonts above (index 0, Minecraft's own, has none). */
   private static final String[] BASE_NAMES = {null, "inter", "inter_bold", "poppins", "poppins_bold", "barlow", "barlow_bold", "chakra_petch", "chakra_petch_bold"};
   /** Each font also comes rasterized at these sizes (font/<name>_oNNN.json), so text is drawn near 1:1. */
   private static final float[] OVERSAMPLES = {0.5F, 0.75F, 1.0F, 1.25F, 1.5F, 2.0F, 3.0F, 4.0F};
   private static final String[] TAGS = {"o050", "o075", "o100", "o125", "o150", "o200", "o300", "o400"};
   private static final IdentifierRef[][] SIZED = new IdentifierRef[BASE_NAMES.length][];

   /**
    * The font rasterized closest to (not below) how big it's drawn: pixelsPerUnit is real screen
    * pixels per font unit. Shrinking a big glyph a lot drops thin strokes; this keeps text crisp.
    */
   public static IdentifierRef getSizedFont(int font, float pixelsPerUnit) {
      if (font <= 0 || font >= BASE_NAMES.length || !(pixelsPerUnit > 0.0F)) {
         return getFont(font);
      }
      if (SIZED[font] == null) {
         IdentifierRef[] ids = new IdentifierRef[TAGS.length];
         for (int i = 0; i < TAGS.length; ++i) {
            ids[i] = IdentifierRef.ofVex(BASE_NAMES[font] + "_" + TAGS[i]);
         }
         SIZED[font] = ids;
      }
      int pick = OVERSAMPLES.length - 1;
      for (int i = 0; i < OVERSAMPLES.length; ++i) {
         if (OVERSAMPLES[i] >= pixelsPerUnit * 0.95F) {
            pick = i;
            break;
         }
      }
      return SIZED[font][pick];
   }

   public static TextRef setSizedFont(String text, int font, float pixelsPerUnit) {
      return TextRef.literal(text).withFont(getSizedFont(font, pixelsPerUnit));
   }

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
