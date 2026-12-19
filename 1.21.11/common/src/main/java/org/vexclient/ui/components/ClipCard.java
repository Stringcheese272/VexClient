package org.vexclient.ui.components;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.vexclient.clips.Clips;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/** One clip in the library: its thumbnail with the length on it, name, and when it was saved. */
public class ClipCard extends Element {
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, h:mm a");
   private static final int TEXT_HEIGHT = 40;
   private final Clips.Clip clip;
   private final Runnable onOpen;

   public ClipCard(Clips.Clip clip, int width, Runnable onOpen) {
      this.clip = clip;
      this.onOpen = onOpen;
      this.width = width;
      this.height = thumbHeight(width) + TEXT_HEIGHT;
   }

   public static int heightFor(int width) {
      return thumbHeight(width) + TEXT_HEIGHT;
   }

   private static int thumbHeight(int width) {
      return width * 9 / 16;
   }

   public void render(RenderScope scope, ElementContext ctx) {
      boolean hovered = ctx.isHovering();
      int radius = Theme.WIDGET_RADIUS.value;
      int thumb = thumbHeight(this.width);
      scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, 1, Theme.PRIMARY.value, Theme.withAlpha(hovered ? 0.22F : 0.06F, hovered ? Theme.ACCENT.value : Theme.FOREGROUND.value));
      IdentifierRef image = Clips.thumbnail(this.clip);
      if (image != null) {
         scope.drawTexture(image, 1, 1, 0.0F, 0.0F, this.width - 2, thumb - 1, 1, 1, 1, 1);
      } else {
         scope.drawRectangle(1, 1, this.width - 2, thumb - 1, Theme.withAlpha(0.08F, Theme.FOREGROUND.value));
         scope.drawTexture(Textures.ICON_CLIPS, (this.width - 20) / 2, (thumb - 20) / 2, 0.0F, 0.0F, 20, 20, Theme.withAlpha(0.35F, Theme.FOREGROUND.value));
      }
      if (hovered) {
         scope.drawRectangle(1, 1, this.width - 2, thumb - 1, 0x55000000);
         int play = 26;
         scope.drawRoundedRectangle((this.width - play) / 2, (thumb - play) / 2, play, play, play / 2, Theme.ACCENT.value);
         scope.drawTexture(Textures.ICON_MEDIA_PLAY, (this.width - 12) / 2 + 1, (thumb - 12) / 2, 0.0F, 0.0F, 12, 12, Theme.ACCENT_FG.value);
      }
      if (this.clip.durationMs() > 0) {
         String length = Clips.formatTime(this.clip.durationMs());
         float scale = 0.5F;
         int w = (int)(Fonts.getWidth(length, Theme.FONT.value) * scale) + 8;
         scope.drawRoundedRectangle(this.width - w - 6, thumb - 16, w, 12, 3, 0xCC000000);
         scope.drawText(scale, length, this.width - w - 2, thumb - 16 + (12 - (int)(Fonts.getHeight() * scale)) / 2, Theme.FONT.value, 0xFFFFFFFF);
      }
      float nameScale = 0.6F;
      float detailScale = 0.5F;
      int textWidth = this.width - 16;
      scope.drawText(nameScale, Fonts.ellipsize(this.clip.name(), Theme.FONT.value, nameScale, textWidth), 8, thumb + 7, Theme.FONT.value, Theme.FOREGROUND.value);
      String date = DATE.format(Instant.ofEpochMilli(this.clip.modified()).atZone(ZoneId.systemDefault()));
      String details = date + "  ·  " + Clips.formatSize(this.clip.sizeBytes());
      scope.drawText(detailScale, Fonts.ellipsize(details, Theme.getBodyFont(), detailScale, textWidth), 8, thumb + 22, Theme.getBodyFont(), Theme.getMutedFg());
   }

   public void click(int mouseX, int mouseY) {
      playClickSound();
      this.onOpen.run();
   }
}
