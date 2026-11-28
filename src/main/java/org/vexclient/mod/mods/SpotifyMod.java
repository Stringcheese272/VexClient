package org.vexclient.mod.mods;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.media.MediaSession;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/** Shows what's playing in Spotify (or any player) in game. Controls live on the Music page. */
public class SpotifyMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showArt = Property.bool(true);
   private static final BoolProperty showProgress = Property.bool(true);
   private static final int WIDTH = 150;
   private static final int HEIGHT = 40;
   private static final int ART = 32;
   private static final ModLayout layout = new ModLayout(WIDTH, HEIGHT);
   /** Scrolling of names too long for the HUD: speed in HUD pixels per second, the pause at the start of each pass, and the space before the name repeats. */
   private static final float MARQUEE_SPEED = 18.0F;
   private static final long MARQUEE_PAUSE_MS = 2000L;
   private static final float MARQUEE_GAP = 24.0F;
   private static String marqueeTitle = "";
   private static long marqueeStart = System.currentTimeMillis();

   public SpotifyMod() {
      super((new ModSpec("Spotify", "spotify")).description("Shows the song playing in Spotify or any other player").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showArt.named("Show album art").description("Show the cover next to the song"),
         showProgress.named("Show progress").description("Show how far into the song you are"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      MediaSession.Track track = MediaSession.current();
      if (track != null) {
         this.render(scope, track.title(), track.artist(), track.art(), track.progress(), MediaSession.formatTime(track.position()) + " / " + MediaSession.formatTime(track.durationMs()), track.durationMs() > 0);
      }
   }

   public void renderDummy(RenderScope scope) {
      MediaSession.Track track = MediaSession.current();
      if (track != null) {
         this.renderHud(scope);
      } else {
         this.render(scope, "Song title", "Artist", null, 0.4F, "1:12 / 3:00", true);
      }
   }

   public boolean showBackground() {
      return MediaSession.current() != null;
   }

   private void render(RenderScope scope, String title, String artist, IdentifierRef art, float progress, String time, boolean hasDuration) {
      int x = 4;
      if (showArt.value) {
         if (art != null) {
            scope.drawTexture(art, 4, 4, 0.0F, 0.0F, ART, ART, 1, 1, 1, 1);
         } else {
            scope.drawRoundedRectangle(4, 4, ART, ART, 4, Theme.withAlpha(0.12F, layout.fgColor.value));
            scope.drawTexture(Textures.ICON_MUSIC, 4 + 9, 4 + 9, 0.0F, 0.0F, 14, 14, Theme.withAlpha(0.6F, layout.fgColor.value));
         }
         x = 4 + ART + 6;
      }

      int width = WIDTH - x - 5;
      int font = layout.font.value;
      if (!title.equals(marqueeTitle)) {
         marqueeTitle = title;
         marqueeStart = System.currentTimeMillis();
      }
      marquee(scope, title, 0.5F, font, layout.fgColor.value, x, 6, width, 10);
      marquee(scope, artist, 0.42F, font, Theme.withAlpha(0.65F, layout.fgColor.value), x, 16, width, 9);
      if (showProgress.value && hasDuration) {
         int barY = 29;
         scope.drawRoundedRectangle(x, barY, width, 2, 1, Theme.withAlpha(0.2F, layout.fgColor.value));
         int filled = Math.round(width * Math.max(0.0F, Math.min(1.0F, progress)));
         if (filled > 0) {
            scope.drawRoundedRectangle(x, barY, filled, 2, 1, Theme.ACCENT.value);
         }
      }
   }

   /**
    * Draws text that fits as is; text too long for the HUD scrolls sideways in a loop, pausing at the
    * start of each pass so the beginning can be read.
    */
   private static void marquee(RenderScope scope, String text, float scale, int font, int color, int x, int y, int width, int height) {
      float textWidth = Fonts.getWidth(text, font) * scale;
      if (textWidth <= width) {
         scope.drawText(scale, text, x, y, font, color);
         return;
      }
      // Whole pixels, so the second copy lands exactly where the first started and the loop has no jump.
      float loop = (float)Math.ceil(textWidth + MARQUEE_GAP);
      long cycle = (long)(loop / MARQUEE_SPEED * 1000.0F) + MARQUEE_PAUSE_MS;
      long t = (System.currentTimeMillis() - marqueeStart) % cycle;
      float offset = t < MARQUEE_PAUSE_MS ? 0.0F : (t - MARQUEE_PAUSE_MS) * MARQUEE_SPEED / 1000.0F;
      scope.enableScissor(x, y - 2, x + width, y + height);
      scope.getMatrixStack().push();
      scope.getMatrixStack().translate(x - offset, (float)y);
      scope.drawText(scale, text, 0, 0, font, color);
      scope.drawText(scale, text, (int)loop, 0, font, color);
      scope.getMatrixStack().pop();
      scope.disableScissor();
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
