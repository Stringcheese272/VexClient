package org.vexclient.ui.components;

import org.vexclient.clips.ClipPlayer;
import org.vexclient.clips.Clips;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/**
 * The clip player on the Clips page: the video, and a control bar under it with play/pause, a
 * seek bar you can click or drag, the time, and the volume.
 */
public class VideoView extends Element {
   private static final int BAR = 30;
   private static final int BUTTON = 22;
   private static final int VOLUME_WIDTH = 60;
   private final ClipPlayer player;
   /** While the seek bar is held: where it's being dragged to (0 to 1), or -1. */
   private float seeking = -1.0F;
   private boolean draggingVolume;

   public VideoView(ClipPlayer player, int width, int height) {
      this.player = player;
      this.width = width;
      this.height = height;
   }

   /** The largest 16:9 box that fits, plus the control bar. */
   public static int[] fit(int maxWidth, int maxHeight) {
      int w = maxWidth;
      int h = w * 9 / 16;
      if (h + BAR > maxHeight) {
         h = maxHeight - BAR;
         w = h * 16 / 9;
      }
      return new int[]{w, h + BAR};
   }

   private int videoHeight() {
      return this.height - BAR;
   }

   public void render(RenderScope scope, ElementContext ctx) {
      this.player.update();
      int vh = this.videoHeight();
      int radius = Theme.WIDGET_RADIUS.value;
      scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, 0xFF000000);
      scope.drawTexture(this.player.texture(), 0, 0, 0.0F, 0.0F, this.width, vh, 1, 1, 1, 1);
      if (!this.player.playing() && ctx.isHovering(0, 0, this.width, vh)) {
         int play = 40;
         scope.drawRoundedRectangle((this.width - play) / 2, (vh - play) / 2, play, play, play / 2, Theme.withAlpha(0.9F, Theme.ACCENT.value));
         scope.drawTexture(Textures.ICON_MEDIA_PLAY, (this.width - 18) / 2 + 1, (vh - 18) / 2, 0.0F, 0.0F, 18, 18, Theme.ACCENT_FG.value);
      }

      // Control bar.
      int barY = vh;
      scope.drawRectangle(0, barY, this.width, BAR, Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
      int buttonY = barY + (BAR - BUTTON) / 2;
      boolean playHovered = ctx.isHovering(6, buttonY, BUTTON, BUTTON);
      if (playHovered) {
         scope.drawRoundedRectangle(6, buttonY, BUTTON, BUTTON, 4, Theme.withAlpha(0.12F, Theme.FOREGROUND.value));
      }
      scope.drawTexture(this.player.playing() ? Textures.ICON_MEDIA_PAUSE : Textures.ICON_MEDIA_PLAY, 6 + 5, buttonY + 5, 0.0F, 0.0F, 12, 12, playHovered ? Theme.ACCENT.value : Theme.FOREGROUND.value);

      long duration = Math.max(1L, this.player.durationMs);
      long position = this.seeking >= 0.0F ? (long)(this.seeking * duration) : this.player.position();
      String time = Clips.formatTime(position) + " / " + Clips.formatTime(this.player.durationMs);
      float timeScale = 0.5F;
      int timeWidth = (int)(Fonts.getWidth(time, Theme.FONT.value) * timeScale);
      int volumeX = this.width - 10 - VOLUME_WIDTH;
      int timeX = volumeX - 22 - 10 - timeWidth;
      scope.drawText(timeScale, time, timeX, barY + (BAR - (int)(Fonts.getHeight() * timeScale)) / 2, Theme.FONT.value, Theme.getMutedFg());

      int seekX = this.seekX();
      int seekWidth = this.seekWidth(timeX);
      boolean seekHovered = this.seeking >= 0.0F || ctx.isHovering(seekX - 4, barY, seekWidth + 8, BAR);
      float progress = Math.max(0.0F, Math.min(1.0F, (float)position / duration));
      int trackHeight = seekHovered ? 6 : 4;
      int trackY = barY + (BAR - trackHeight) / 2;
      scope.drawProgressBar(seekX, trackY, seekWidth, trackHeight, trackHeight / 2, Theme.withAlpha(0.18F, Theme.FOREGROUND.value), Theme.ACCENT.value, progress);
      if (seekHovered) {
         int knob = 10;
         scope.drawRoundedRectangle(seekX + (int)(seekWidth * progress) - knob / 2, barY + (BAR - knob) / 2, knob, knob, knob / 2, Theme.FOREGROUND.value);
      }

      scope.drawTexture(Textures.ICON_VOLUME, volumeX - 22, barY + (BAR - 12) / 2, 0.0F, 0.0F, 12, 12, Theme.getMutedFg());
      int volumeY = barY + (BAR - 4) / 2;
      scope.drawProgressBar(volumeX, volumeY, VOLUME_WIDTH, 4, 2, Theme.withAlpha(0.18F, Theme.FOREGROUND.value), Theme.FOREGROUND.value, this.player.volume());
   }

   private int seekX() {
      return 6 + BUTTON + 10;
   }

   private int seekWidth(int timeX) {
      return Math.max(20, timeX - 12 - this.seekX());
   }

   private int timeX() {
      long d = this.player.durationMs;
      String time = Clips.formatTime(d) + " / " + Clips.formatTime(d);
      int timeWidth = (int)(Fonts.getWidth(time, Theme.FONT.value) * 0.5F);
      return this.width - 10 - VOLUME_WIDTH - 22 - 10 - timeWidth;
   }

   public void mouseClicked(double mouseX, double mouseY, int button) {
      if (mouseX < 0 || mouseY < 0 || mouseX > this.width || mouseY > this.height) {
         return;
      }
      int vh = this.videoHeight();
      if (mouseY < vh) {
         this.player.togglePlay();
         return;
      }
      int buttonY = vh + (BAR - BUTTON) / 2;
      if (mouseX >= 6 && mouseX <= 6 + BUTTON && mouseY >= buttonY && mouseY <= buttonY + BUTTON) {
         playClickSound();
         this.player.togglePlay();
         return;
      }
      int volumeX = this.width - 10 - VOLUME_WIDTH;
      if (mouseX >= volumeX - 4 && mouseX <= volumeX + VOLUME_WIDTH + 4) {
         this.draggingVolume = true;
         this.setVolume(mouseX);
         return;
      }
      int seekX = this.seekX();
      int seekWidth = this.seekWidth(this.timeX());
      if (mouseX >= seekX - 4 && mouseX <= seekX + seekWidth + 4) {
         this.seeking = this.fraction(mouseX, seekX, seekWidth);
      }
   }

   public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      if (this.seeking >= 0.0F) {
         this.seeking = this.fraction(mouseX, this.seekX(), this.seekWidth(this.timeX()));
      } else if (this.draggingVolume) {
         this.setVolume(mouseX);
      }
   }

   public void mouseReleased(double mouseX, double mouseY, int button) {
      if (this.seeking >= 0.0F) {
         this.player.seek((long)(this.seeking * this.player.durationMs));
         this.seeking = -1.0F;
      }
      this.draggingVolume = false;
   }

   private void setVolume(double mouseX) {
      int volumeX = this.width - 10 - VOLUME_WIDTH;
      this.player.setVolume(this.fraction(mouseX, volumeX, VOLUME_WIDTH));
   }

   private float fraction(double mouseX, int x, int width) {
      return (float)Math.max(0.0, Math.min(1.0, (mouseX - x) / width));
   }
}
