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

/**
 * Spotify: the song playing in Spotify or any other player, with its cover and progress. In the HUD
 * mover its previous / play-pause / next buttons can be clicked, and the bar dragged to seek.
 */
public class SpotifyMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showArt = Property.bool(true);
   private static final BoolProperty showProgress = Property.bool(true);
   private static final BoolProperty showControls = Property.bool(true);
   private static final int WIDTH = 150;
   private static final int HEIGHT = 40;
   private static final int CONTROLS_HEIGHT = 54;
   private static final int ART = 32;
   private static final ModLayout layout = new ModLayout(WIDTH, HEIGHT);

   private static final float MARQUEE_SPEED = 18.0F;
   private static final long MARQUEE_PAUSE_MS = 2000L;
   private static final float MARQUEE_GAP = 24.0F;
   private static String marqueeTitle = "";
   private static long marqueeStart = System.currentTimeMillis();

   // Bar and buttons, in the HUD's own coordinates.
   private static final int BAR_Y = 29;
   private static final int BAR_HEIGHT = 3;
   /** Extra space above and below the bar that still grabs it. */
   private static final int BAR_GRAB = 4;
   private static final int BUTTON = 12;
   private static final int BUTTON_ICON = 8;
   private static final int BUTTON_GAP = 6;
   private static final int CONTROLS_Y = 39;

   private static int hoverX = -1;
   private static int hoverY = -1;
   /** While the bar is being dragged: where it would seek to (0 to 1), or -1. */
   private static float seeking = -1.0F;

   public SpotifyMod() {
      super((new ModSpec("Spotify", "spotify")).description("Shows the song playing in Spotify or any other player").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showArt.named("Show album art").description("Show the cover next to the song"),
         showProgress.named("Show progress").description("Show how far into the song you are; drag it in the HUD mover to skip ahead or back"),
         showControls.named("Show controls").description("Previous, play/pause and next buttons, clickable in the HUD mover"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      MediaSession.Track track = MediaSession.current();
      if (track != null) {
         this.render(scope, track.title(), track.artist(), track.art(), track.progress(), track.position(), track.durationMs(), track.playing());
      }
   }

   public void renderDummy(RenderScope scope) {
      MediaSession.Track track = MediaSession.current();
      if (track != null) {
         this.renderHud(scope);
      } else {
         this.render(scope, "Song title", "Artist", null, 0.4F, 72000L, 180000L, true);
      }
   }

   public boolean showBackground() {
      return MediaSession.current() != null;
   }

   private void render(RenderScope scope, String title, String artist, IdentifierRef art, float progress, long positionMs, long durationMs, boolean playing) {
      layout.height = showControls.value ? CONTROLS_HEIGHT : HEIGHT;
      int x = textX();
      if (showArt.value) {
         if (art != null) {
            scope.drawTexture(art, 4, 4, 0.0F, 0.0F, ART, ART, 1, 1, 1, 1);
         } else {
            scope.drawRoundedRectangle(4, 4, ART, ART, 4, Theme.withAlpha(0.12F, layout.fgColor.value));
            scope.drawTexture(Textures.ICON_MUSIC, 4 + 9, 4 + 9, 0.0F, 0.0F, 14, 14, Theme.withAlpha(0.6F, layout.fgColor.value));
         }
      }

      int width = textWidth();
      int font = layout.font.value;
      if (!title.equals(marqueeTitle)) {
         marqueeTitle = title;
         marqueeStart = System.currentTimeMillis();
      }
      marquee(scope, title, 0.5F, font, layout.fgColor.value, x, 6, width, 10);
      marquee(scope, artist, 0.42F, font, Theme.withAlpha(0.65F, layout.fgColor.value), x, 16, width, 9);
      boolean hasDuration = durationMs > 0;
      if (showProgress.value && hasDuration) {
         boolean barHovered = seeking >= 0.0F || onBar(hoverX, hoverY);
         float shown = seeking >= 0.0F ? seeking : progress;
         int height = barHovered ? BAR_HEIGHT + 1 : BAR_HEIGHT;
         int y = BAR_Y - (height - BAR_HEIGHT) / 2;
         scope.drawProgressBar(x, y, width, height, height / 2, Theme.withAlpha(0.2F, layout.fgColor.value), Theme.ACCENT.value, shown);
         if (barHovered) {
            int knobX = x + Math.round(width * Math.max(0.0F, Math.min(1.0F, shown)));
            scope.drawRoundedRectangle(knobX - 3, BAR_Y - 2, 6, 6 + BAR_HEIGHT - 3, 3, layout.fgColor.value);
         }
      }

      if (showControls.value) {
         // Times at the ends of the controls row, buttons in the middle.
         float timeScale = 0.36F;
         int timeY = CONTROLS_Y + (BUTTON - (int)(Fonts.getHeight() * timeScale)) / 2;
         if (hasDuration) {
            long shownMs = seeking >= 0.0F ? (long)(seeking * durationMs) : positionMs;
            String elapsed = MediaSession.formatTime(shownMs);
            String total = MediaSession.formatTime(durationMs);
            int muted = Theme.withAlpha(0.6F, layout.fgColor.value);
            scope.drawText(timeScale, elapsed, x, timeY, font, muted);
            scope.drawText(timeScale, total, x + width - (int)(Fonts.getWidth(total, font) * timeScale), timeY, font, muted);
         }
         for (int i = 0; i < 3; ++i) {
            int bx = buttonX(i);
            boolean hovered = onButton(i, hoverX, hoverY);
            if (hovered) {
               scope.drawRoundedRectangle(bx, CONTROLS_Y, BUTTON, BUTTON, 3, Theme.withAlpha(0.15F, layout.fgColor.value));
            }
            IdentifierRef icon = switch (i) {
               case 0 -> Textures.ICON_MEDIA_PREV;
               case 1 -> playing ? Textures.ICON_MEDIA_PAUSE : Textures.ICON_MEDIA_PLAY;
               default -> Textures.ICON_MEDIA_NEXT;
            };
            int inset = (BUTTON - BUTTON_ICON) / 2;
            scope.drawTexture(icon, bx + inset, CONTROLS_Y + inset, 0.0F, 0.0F, BUTTON_ICON, BUTTON_ICON, hovered ? Theme.ACCENT.value : layout.fgColor.value);
         }
      }
   }

   // ---------- Clicking in the HUD mover ----------

   public void hudHover(int x, int y) {
      hoverX = x;
      hoverY = y;
   }

   public boolean hudClicked(int x, int y) {
      MediaSession.Track track = MediaSession.current();
      if (track == null) {
         return false;
      }
      if (showControls.value) {
         for (int i = 0; i < 3; ++i) {
            if (onButton(i, x, y)) {
               switch (i) {
                  case 0 -> MediaSession.previous();
                  case 1 -> MediaSession.togglePlayPause();
                  default -> MediaSession.next();
               }
               return true;
            }
         }
      }
      if (showProgress.value && track.durationMs() > 0 && onBar(x, y)) {
         seeking = barFraction(x);
         return true;
      }
      return false;
   }

   public void hudDragged(int x, int y) {
      if (seeking >= 0.0F) {
         seeking = barFraction(x);
      }
   }

   public void hudReleased(int x, int y) {
      if (seeking >= 0.0F) {
         MediaSession.Track track = MediaSession.current();
         if (track != null && track.durationMs() > 0) {
            MediaSession.seek((long)(seeking * track.durationMs()));
         }
         seeking = -1.0F;
      }
   }

   private static int textX() {
      return showArt.value ? 4 + ART + 6 : 4;
   }

   private static int textWidth() {
      return WIDTH - textX() - 5;
   }

   private static boolean onBar(int x, int y) {
      int left = textX();
      return x >= left - 2 && x <= left + textWidth() + 2 && y >= BAR_Y - BAR_GRAB && y <= BAR_Y + BAR_HEIGHT + BAR_GRAB;
   }

   private static float barFraction(int x) {
      return Math.max(0.0F, Math.min(1.0F, (float)(x - textX()) / (float)textWidth()));
   }

   private static int buttonX(int index) {
      int center = textX() + textWidth() / 2;
      return center - BUTTON / 2 + (index - 1) * (BUTTON + BUTTON_GAP);
   }

   private static boolean onButton(int index, int x, int y) {
      int bx = buttonX(index);
      return x >= bx && x < bx + BUTTON && y >= CONTROLS_Y && y < CONTROLS_Y + BUTTON;
   }

   private static void marquee(RenderScope scope, String text, float scale, int font, int color, int x, int y, int width, int height) {
      float textWidth = Fonts.getWidth(text, font) * scale;
      if (textWidth <= width) {
         scope.drawText(scale, text, x, y, font, color);
         return;
      }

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
