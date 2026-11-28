package org.vexclient.ui;

public class Utils {
   public static boolean isHovering(int mouseX, int mouseY, int elementWidth, int elementHeight, float elementScale) {
      return mouseX >= 0 && (float)mouseX <= (float)elementWidth * elementScale && mouseY >= 0 && (float)mouseY <= (float)elementHeight * elementScale;
   }

   public static char getCharFromKey(int keyCode, int modifiers) {
      boolean shift = (modifiers & 1) != 0;
      if (keyCode >= 65 && keyCode <= 90) {
         return (char)(shift ? 65 + (keyCode - 65) : 97 + (keyCode - 65));
      } else if (keyCode >= 48 && keyCode <= 57) {
         return shift ? ")!@#$%^&*(".charAt(keyCode - 48) : (char)(48 + (keyCode - 48));
      } else {
         int var10000;
         switch (keyCode) {
            case 32 -> var10000 = 32;
            case 39 -> var10000 = shift ? 34 : 39;
            case 44 -> var10000 = shift ? 60 : 44;
            case 45 -> var10000 = shift ? 95 : 45;
            case 46 -> var10000 = shift ? 62 : 46;
            case 47 -> var10000 = shift ? 63 : 47;
            case 59 -> var10000 = shift ? 58 : 59;
            case 61 -> var10000 = shift ? 43 : 61;
            case 91 -> var10000 = shift ? 123 : 91;
            case 92 -> var10000 = shift ? 124 : 92;
            case 93 -> var10000 = shift ? 125 : 93;
            case 96 -> var10000 = shift ? 126 : 96;
            default -> var10000 = 0;
         }

         return (char)var10000;
      }
   }

   public static String nameFromId(String id) {
      StringBuilder builder = new StringBuilder();

      for(String word : id.split("_")) {
         if (!word.isEmpty()) {
            if (!builder.isEmpty()) {
               builder.append(' ');
            }

            builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
         }
      }

      return builder.toString();
   }
}
