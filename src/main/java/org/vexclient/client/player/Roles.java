package org.vexclient.client.player;

/**
 * Role badges, given out by the VexClient server (roles.json there). A role swaps the VexClient
 * logo next to a player's name for one with a colored star: red for owner, blue for dev, gold for VIP, pink (FF21FF) for media.
 */
public class Roles {
   /** VexClient's own font for the icon, so it can't clash with other mods' glyphs in Minecraft's font. */
   public static final net.minecraft.network.chat.FontDescription ICON_FONT = new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("vexclient", "icon"));
   private static final String LOGO = "";
   private static final String OWNER_LOGO = "";
   private static final String DEV_LOGO = "";
   private static final String VIP_LOGO = "";
   private static final String MEDIA_LOGO = "";

   /** The logo glyph for this player: plain, or with their role's star (original art with "Legacy logo"). */
   public static String getVexIndicator(VexPlayer player) {
      String glyph = glyphFor(player);
      // The legacy badges sit 0x10 after the new ones in the icon font.
      return org.vexclient.config.Config.legacyLogo.value ? String.valueOf((char)(glyph.charAt(0) + 0x10)) : glyph;
   }

   private static String glyphFor(VexPlayer player) {
      if (player != null && player.role != null) {
         switch (player.role) {
            case "owner" -> {
               return OWNER_LOGO;
            }
            case "dev" -> {
               return DEV_LOGO;
            }
            case "vip" -> {
               return VIP_LOGO;
            }
            case "media" -> {
               return MEDIA_LOGO;
            }
            default -> {
            }
         }
      }
      return LOGO;
   }

   /** The logo is drawn in its own colors (the stars are part of the image). */
   public static int getIconColor(VexPlayer player) {
      return 16777215;
   }
}
