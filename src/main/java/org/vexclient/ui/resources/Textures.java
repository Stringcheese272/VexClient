package org.vexclient.ui.resources;

import java.io.IOException;
import java.io.InputStream;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

public class Textures {
   public static final IdentifierRef CROSSHAIR_RANGE = IdentifierRef.ofVex("textures/gui/hud/crosshair_range.png");
   public static final IdentifierRef ICON_MODS = IdentifierRef.ofVex("textures/gui/components/mods.svg");
   public static final IdentifierRef ICON_SETTINGS = IdentifierRef.ofVex("textures/gui/components/settings.svg");
   public static final IdentifierRef ICON_MOD_MENU = IdentifierRef.ofVex("textures/gui/components/modmenu.svg");
   public static final IdentifierRef ICON_MUSIC = IdentifierRef.ofVex("textures/gui/components/music.svg");
   public static final IdentifierRef ICON_PROFILES = IdentifierRef.ofVex("textures/gui/components/profiles.svg");
   public static final IdentifierRef ICON_DOWNLOAD = IdentifierRef.ofVex("textures/gui/components/download.svg");
   public static final IdentifierRef ICON_DISCOVER = IdentifierRef.ofVex("textures/gui/components/discover.svg");
   public static final IdentifierRef ICON_MODULES = IdentifierRef.ofVex("textures/gui/components/modules.svg");
   public static final IdentifierRef ICON_MEDIA_PREV = IdentifierRef.ofVex("textures/gui/components/media_prev.svg");
   public static final IdentifierRef ICON_MEDIA_NEXT = IdentifierRef.ofVex("textures/gui/components/media_next.svg");
   public static final IdentifierRef ICON_MEDIA_PLAY = IdentifierRef.ofVex("textures/gui/components/media_play.svg");
   public static final IdentifierRef ICON_MEDIA_PAUSE = IdentifierRef.ofVex("textures/gui/components/media_pause.svg");
   public static final IdentifierRef ICON_CLOSE = IdentifierRef.ofVex("textures/gui/components/close.svg");
   public static final IdentifierRef ICON_SEARCH = IdentifierRef.ofVex("textures/gui/components/search.svg");
   public static final IdentifierRef ICON_SLIDERS = IdentifierRef.ofVex("textures/gui/components/sliders.svg");
   public static final IdentifierRef ICON_COIN = IdentifierRef.ofVex("textures/gui/components/coin.svg");
   public static final IdentifierRef ICON_COSMETICS = IdentifierRef.ofVex("textures/gui/components/cosmetics.svg");
   /** The Vex coin in full colour (a picture, not an icon to tint). */
   public static final IdentifierRef COIN_IMAGE = IdentifierRef.ofVex("textures/gui/coin.png");
   public static final IdentifierRef ICON_CLIPS = IdentifierRef.ofVex("textures/gui/components/clips.svg");
   public static final IdentifierRef ICON_FOLDER = IdentifierRef.ofVex("textures/gui/components/folder.svg");
   public static final IdentifierRef ICON_TRASH = IdentifierRef.ofVex("textures/gui/components/trash.svg");
   public static final IdentifierRef ICON_EXTERNAL = IdentifierRef.ofVex("textures/gui/components/external.svg");
   public static final IdentifierRef ICON_VOLUME = IdentifierRef.ofVex("textures/gui/components/volume.svg");
   public static final IdentifierRef ICON_PENCIL = IdentifierRef.ofVex("textures/gui/components/pencil.svg");
   public static final IdentifierRef ICON_STAR = IdentifierRef.ofVex("textures/gui/components/star.svg");
   public static final IdentifierRef ICON_STAR_FILLED = IdentifierRef.ofVex("textures/gui/components/star_filled.svg");
   public static final IdentifierRef ICON_PALETTE = IdentifierRef.ofVex("textures/gui/components/palette.svg");
   public static final IdentifierRef ICON_ANIMATIONS = IdentifierRef.ofVex("textures/gui/components/animations.svg");
   public static final IdentifierRef ICON_RESET = IdentifierRef.ofVex("textures/gui/components/reset.svg");
   public static final IdentifierRef ICON_CHEVRON_LEFT = IdentifierRef.ofVex("textures/gui/components/chevron_left.svg");
   public static final IdentifierRef ICON_CHEVRON_RIGHT = IdentifierRef.ofVex("textures/gui/components/chevron_right.svg");
   public static final IdentifierRef ICON_CHEVRON_DOWN = IdentifierRef.ofVex("textures/gui/components/chevron_down.svg");
   public static final IdentifierRef ICON_CHECK = IdentifierRef.ofVex("textures/gui/components/check.svg");
   public static final IdentifierRef ICON_LOCK = IdentifierRef.ofVex("textures/gui/components/lock.svg");
   public static final IdentifierRef LOGO = IdentifierRef.ofVex("textures/logo/logo.png");
   public static final IdentifierRef LOGO_LEGACY = IdentifierRef.ofVex("textures/logo/logo_legacy.png");

   /** The logo to draw: the original one when "Legacy logo" is on. */
   public static IdentifierRef logo() {
      return org.vexclient.config.Config.legacyLogo.value ? LOGO_LEGACY : LOGO;
   }
   public static final IdentifierRef LOGO_TEXT = IdentifierRef.ofVex("textures/logo/text.png");
   public static final IdentifierRef LOGO_TEXT_BIG = IdentifierRef.ofVex("textures/logo/text_big.png");
   public static final IdentifierRef SPLASH = IdentifierRef.ofVex("textures/gui/splash.png");

   public static boolean exists(IdentifierRef texture) {
      try {
         InputStream in = Providers.vex.getClient().getResource(texture);

         boolean var2;
         try {
            var2 = in != null;
         } catch (Throwable var5) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (in != null) {
            in.close();
         }

         return var2;
      } catch (IOException var6) {
         return false;
      }
   }

   public static IdentifierRef getModIcon(String modId) {
      return IdentifierRef.ofVex("textures/gui/mod/" + modId + ".svg");
   }
}
