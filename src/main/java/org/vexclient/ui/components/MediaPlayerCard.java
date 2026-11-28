package org.vexclient.ui.components;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.media.MediaSession;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/**
 * The Music page's player, filling the panel: a big cover on top, then the song and artist, the
 * previous / play-pause / next buttons, and the progress bar with the elapsed and total time.
 */
public class MediaPlayerCard extends Element {
   private static final int TEXT_BLOCK = 150;
   private static final int GAP = 16;
   private static final int MAIN_BUTTON = 44;
   private static final int SIDE_BUTTON = 36;
   private static final int BUTTON_GAP = 18;
   private static final float TITLE_SCALE = 1.0F;
   private static final float ARTIST_SCALE = 0.75F;
   private static final float TIME_SCALE = 0.62F;

   public MediaPlayerCard(int width, int height) {
      this.width = width;
      this.height = height;
   }

   private int coverSize() {
      return Math.max(40, Math.min(this.height - TEXT_BLOCK - GAP, (int)(this.width * 0.7F)));
   }

   private int coverY() {
      int content = this.coverSize() + GAP + TEXT_BLOCK;
      return Math.max(0, (this.height - content) / 2);
   }

   private int buttonsY() {
      return this.coverY() + this.coverSize() + GAP + 58;
   }

   /** Left edge of button 0 (previous), 1 (play/pause) or 2 (next). */
   private int buttonX(int button) {
      int center = this.width / 2;
      return switch (button) {
         case 0 -> center - MAIN_BUTTON / 2 - BUTTON_GAP - SIDE_BUTTON;
         case 1 -> center - MAIN_BUTTON / 2;
         default -> center + MAIN_BUTTON / 2 + BUTTON_GAP;
      };
   }

   private static int buttonSize(int button) {
      return button == 1 ? MAIN_BUTTON : SIDE_BUTTON;
   }

   private int buttonY(int button) {
      return this.buttonsY() + (MAIN_BUTTON - buttonSize(button)) / 2;
   }

   public void render(RenderScope scope, ElementContext ctx) {
      MediaSession.Track track = MediaSession.current();
      int cover = this.coverSize();
      int coverX = (this.width - cover) / 2;
      int coverY = this.coverY();
      int textWidth = Math.min(this.width, Math.max(cover, 420));
      int titleY = coverY + cover + GAP;

      if (track != null && track.art() != null) {
         scope.drawTexture(track.art(), coverX, coverY, 0.0F, 0.0F, cover, cover, 1, 1, 1, 1);
      } else {
         scope.drawRoundedRectangle(coverX, coverY, cover, cover, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
         int icon = cover / 4;
         scope.drawTexture(Textures.ICON_MUSIC, coverX + (cover - icon) / 2, coverY + (cover - icon) / 2, 0.0F, 0.0F, icon, icon, Theme.getMutedFg());
      }

      if (track == null) {
         this.centered(scope, "Nothing playing", TITLE_SCALE, Theme.FONT.value, Theme.FOREGROUND.value, titleY, textWidth);
         String hint = MediaSession.SUPPORTED ? "Play a song in Spotify, a browser or any player." : "Media controls only work on Windows.";
         this.centered(scope, hint, ARTIST_SCALE, Theme.getBodyFont(), Theme.getMutedFg(), titleY + 24, textWidth);
         return;
      }

      this.centered(scope, track.title(), TITLE_SCALE, Theme.FONT.value, Theme.FOREGROUND.value, titleY, textWidth);
      this.centered(scope, track.artist(), ARTIST_SCALE, Theme.getBodyFont(), Theme.getMutedFg(), titleY + 24, textWidth);

      for (int i = 0; i < 3; ++i) {
         int size = buttonSize(i);
         int x = this.buttonX(i);
         int y = this.buttonY(i);
         boolean hovered = ctx.isHovering(x, y, size, size);
         boolean main = i == 1;
         if (main) {
            scope.drawRoundedRectangle(x, y, size, size, size / 2, hovered ? Theme.withAlpha(0.85F, Theme.ACCENT.value) : Theme.ACCENT.value);
         } else if (hovered) {
            scope.drawRoundedRectangle(x, y, size, size, size / 2, Theme.withAlpha(0.1F, Theme.FOREGROUND.value));
         }
         int icon = main ? 20 : 18;
         int color = main ? Theme.ACCENT_FG.value : (hovered ? Theme.FOREGROUND.value : Theme.withAlpha(0.8F, Theme.FOREGROUND.value));
         scope.drawTexture(icon(i, track.playing()), x + (size - icon) / 2, y + (size - icon) / 2, 0.0F, 0.0F, icon, icon, color);
      }

      int barY = this.buttonsY() + MAIN_BUTTON + 20;
      String elapsed = MediaSession.formatTime(track.position());
      String total = track.durationMs() > 0 ? MediaSession.formatTime(track.durationMs()) : "--:--";
      int timeWidth = (int)(Fonts.getWidth("00:00", Theme.getBodyFont()) * TIME_SCALE);
      int barWidth = Math.min(this.width - (timeWidth + 12) * 2, Math.max(cover, 460));
      int barX = (this.width - barWidth) / 2;
      int timeY = barY + 2 - (int)(Fonts.getHeight() * TIME_SCALE / 2);
      int elapsedWidth = (int)(Fonts.getWidth(elapsed, Theme.getBodyFont()) * TIME_SCALE);
      scope.drawText(TIME_SCALE, elapsed, barX - 10 - elapsedWidth, timeY, Theme.getBodyFont(), Theme.getMutedFg());
      scope.drawText(TIME_SCALE, total, barX + barWidth + 10, timeY, Theme.getBodyFont(), Theme.getMutedFg());
      scope.drawRoundedRectangle(barX, barY, barWidth, 4, 2, Theme.withAlpha(0.14F, Theme.FOREGROUND.value));
      int filled = Math.round(barWidth * Math.max(0.0F, Math.min(1.0F, track.progress())));
      if (filled > 0) {
         scope.drawRoundedRectangle(barX, barY, filled, 4, 2, Theme.ACCENT.value);
      }
   }

   private void centered(RenderScope scope, String text, float scale, int font, int color, int y, int maxWidth) {
      String shown = Fonts.ellipsize(text, font, scale, maxWidth);
      int width = (int)(Fonts.getWidth(shown, font) * scale);
      scope.drawText(scale, shown, (this.width - width) / 2, y, font, color);
   }

   private static IdentifierRef icon(int button, boolean playing) {
      return switch (button) {
         case 0 -> Textures.ICON_MEDIA_PREV;
         case 1 -> playing ? Textures.ICON_MEDIA_PAUSE : Textures.ICON_MEDIA_PLAY;
         default -> Textures.ICON_MEDIA_NEXT;
      };
   }

   public void click(int mouseX, int mouseY) {
      if (MediaSession.current() == null) {
         return;
      }
      for (int i = 0; i < 3; ++i) {
         int size = buttonSize(i);
         int x = this.buttonX(i);
         int y = this.buttonY(i);
         if (mouseX >= x && mouseX <= x + size && mouseY >= y && mouseY <= y + size) {
            playClickSound();
            switch (i) {
               case 0 -> MediaSession.previous();
               case 1 -> MediaSession.togglePlayPause();
               default -> MediaSession.next();
            }
            return;
         }
      }
   }
}
