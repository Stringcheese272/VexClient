package org.vexclient.ui.components;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.media.MediaSession;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

public class MediaPlayerCard extends Element {
   private static final int TEXT_BLOCK = 184;
   private static final int GAP = 16;
   private static final int MAIN_BUTTON = 44;
   private static final int SIDE_BUTTON = 36;
   private static final int BUTTON_GAP = 18;
   private static final float TITLE_SCALE = 1.0F;
   private static final float ARTIST_SCALE = 0.75F;
   private static final float TIME_SCALE = 0.62F;
   private static final int VOLUME_BAR = 120;
   /** How far above and below a bar a click still grabs it. */
   private static final int GRAB = 8;
   private static final int NONE = 0, SEEK = 1, VOLUME = 2;
   /** What's being dragged (kept across screen rebuilds) and, for the song, where it would jump to. */
   private static int dragging = NONE;
   private static float seekPreview = -1.0F;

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

   private int barY() {
      return this.buttonsY() + MAIN_BUTTON + 20;
   }

   private int barWidth() {
      int timeWidth = (int)(Fonts.getWidth("00:00", Theme.getBodyFont()) * TIME_SCALE);
      return Math.min(this.width - (timeWidth + 12) * 2, Math.max(this.coverSize(), 460));
   }

   private int barX() {
      return (this.width - this.barWidth()) / 2;
   }

   private int volumeY() {
      return this.barY() + 26;
   }

   /** The volume bar's left end: the icon, bar and percentage are centered as one row. */
   private int volumeX() {
      return (this.width - VOLUME_BAR) / 2 + 6;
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

      int barY = this.barY();
      int barWidth = this.barWidth();
      int barX = this.barX();
      float progress = dragging == SEEK && seekPreview >= 0.0F ? seekPreview : track.progress();
      long shownMs = dragging == SEEK && seekPreview >= 0.0F ? (long)(seekPreview * track.durationMs()) : track.position();
      String elapsed = MediaSession.formatTime(shownMs);
      String total = track.durationMs() > 0 ? MediaSession.formatTime(track.durationMs()) : "--:--";
      int timeY = barY + 2 - (int)(Fonts.getHeight() * TIME_SCALE / 2);
      int elapsedWidth = (int)(Fonts.getWidth(elapsed, Theme.getBodyFont()) * TIME_SCALE);
      scope.drawText(TIME_SCALE, elapsed, barX - 10 - elapsedWidth, timeY, Theme.getBodyFont(), Theme.getMutedFg());
      scope.drawText(TIME_SCALE, total, barX + barWidth + 10, timeY, Theme.getBodyFont(), Theme.getMutedFg());
      boolean seekable = track.durationMs() > 0;
      boolean seekHot = seekable && (dragging == SEEK || (dragging == NONE && ctx.isHovering(barX, barY - GRAB, barWidth, 4 + GRAB * 2)));
      scope.drawProgressBar(barX, barY, barWidth, 4, 2, Theme.withAlpha(0.14F, Theme.FOREGROUND.value), Theme.ACCENT.value, progress);
      if (seekHot) {
         drawKnob(scope, barX + Math.round(barWidth * progress), barY + 2);
      }

      // Volume: the playing app's own volume, as in Windows' volume mixer.
      float level = MediaSession.volume();
      int volY = this.volumeY();
      int volX = this.volumeX();
      boolean hasVolume = level >= 0.0F;
      int iconSize = 14;
      int iconColor = hasVolume ? Theme.getMutedFg() : Theme.withAlpha(0.35F, Theme.FOREGROUND.value);
      scope.drawTexture(Textures.ICON_VOLUME, volX - iconSize - 10, volY + 2 - iconSize / 2, 0.0F, 0.0F, iconSize, iconSize, iconColor);
      if (hasVolume) {
         boolean volHot = dragging == VOLUME || (dragging == NONE && ctx.isHovering(volX, volY - GRAB, VOLUME_BAR, 4 + GRAB * 2));
         scope.drawProgressBar(volX, volY, VOLUME_BAR, 4, 2, Theme.withAlpha(0.14F, Theme.FOREGROUND.value), Theme.ACCENT.value, level);
         if (volHot) {
            drawKnob(scope, volX + Math.round(VOLUME_BAR * level), volY + 2);
         }
         String percent = Math.round(level * 100.0F) + "%";
         scope.drawText(TIME_SCALE, percent, volX + VOLUME_BAR + 10, volY + 2 - (int)(Fonts.getHeight() * TIME_SCALE / 2), Theme.getBodyFont(), Theme.getMutedFg());
      } else {
         scope.drawProgressBar(volX, volY, VOLUME_BAR, 4, 2, Theme.withAlpha(0.07F, Theme.FOREGROUND.value), 0, 0.0F);
         String hint = "This app's volume can't be changed here";
         int hintWidth = (int)(Fonts.getWidth(hint, Theme.getBodyFont()) * TIME_SCALE);
         scope.drawText(TIME_SCALE, hint, (this.width - hintWidth) / 2, volY + 12, Theme.getBodyFont(), Theme.withAlpha(0.45F, Theme.FOREGROUND.value));
      }
   }

   private static void drawKnob(RenderScope scope, int cx, int cy) {
      int size = 12;
      scope.drawRoundedRectangle(cx - size / 2, cy - size / 2, size, size, size / 2, Theme.FOREGROUND.value);
   }

   private float seekFraction(double mouseX) {
      return (float)Math.max(0.0, Math.min(1.0, (mouseX - this.barX()) / this.barWidth()));
   }

   private float volumeFraction(double mouseX) {
      return (float)Math.max(0.0, Math.min(1.0, (mouseX - this.volumeX()) / VOLUME_BAR));
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      MediaSession.Track track = MediaSession.current();
      if (button != 0 || track == null) {
         return;
      }
      int barX = this.barX(), barY = this.barY(), barWidth = this.barWidth();
      if (track.durationMs() > 0 && mouseX >= barX - 4 && mouseX <= barX + barWidth + 4 && mouseY >= barY - GRAB && mouseY <= barY + 4 + GRAB) {
         dragging = SEEK;
         seekPreview = this.seekFraction(mouseX);
         return;
      }
      int volX = this.volumeX(), volY = this.volumeY();
      if (MediaSession.volume() >= 0.0F && mouseX >= volX - 4 && mouseX <= volX + VOLUME_BAR + 4 && mouseY >= volY - GRAB && mouseY <= volY + 4 + GRAB) {
         dragging = VOLUME;
         MediaSession.setVolume(this.volumeFraction(mouseX));
      }
   }

   public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (dragging == SEEK) {
         seekPreview = this.seekFraction(mouseX);
      } else if (dragging == VOLUME) {
         MediaSession.setVolume(this.volumeFraction(mouseX));
      }
   }

   public void mouseReleased(double mouseX, double mouseY, int button) {
      if (dragging == SEEK) {
         MediaSession.Track track = MediaSession.current();
         if (track != null && track.durationMs() > 0) {
            // Jump once, where the bar was let go, rather than at every step of the drag.
            MediaSession.seek((long)(this.seekFraction(mouseX) * track.durationMs()));
         }
      }
      dragging = NONE;
      seekPreview = -1.0F;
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
