package org.vexclient.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.vexclient.config.Theme;
import org.vexclient.ui.resources.Fonts;

/**
 * VexClient's notifications: a small card that slides in at the top right with a light ding, then
 * fades away. Shown over the menus and in game (sizes are GUI pixels).
 */
public final class Toasts {
   public enum Kind {
      INFO, SUCCESS, ERROR
   }

   private static final long SLIDE_MS = 220L;
   private static final long FADE_MS = 300L;
   private static final int MAX_SHOWN = 4;
   private static final int WIDTH = 116;
   private static final int PAD = 5;
   private static final float TITLE_SCALE = 0.42F;
   private static final float TEXT_SCALE = 0.36F;
   private static final List<Toast> TOASTS = new ArrayList<>();

   private Toasts() {
   }

   private record Toast(String title, List<String> lines, Kind kind, long start, long life) {
   }

   public static void info(String title, String message) {
      show(title, message, Kind.INFO);
   }

   public static void success(String title, String message) {
      show(title, message, Kind.SUCCESS);
   }

   public static void error(String title, String message) {
      show(title, message, Kind.ERROR);
   }

   /** Shows a notification (any thread). message may be empty. */
   public static void show(String title, String message, Kind kind) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         String text = message == null ? "" : message;
         long life = Math.min(7000L, (kind == Kind.ERROR ? 4500L : 3200L) + text.length() * 25L);
         synchronized (TOASTS) {
            // The same message again just restarts its timer, instead of stacking copies.
            TOASTS.removeIf(t -> t.title.equals(title) && String.join(" ", t.lines).equals(text.trim()));
            TOASTS.add(new Toast(title, wrap(text), kind, System.currentTimeMillis(), life));
            while (TOASTS.size() > MAX_SHOWN) {
               TOASTS.remove(0);
            }
         }
         ding(kind);
      });
   }

   /** A soft bell: higher when things went well, lower for a problem. */
   private static void ding(Kind kind) {
      float pitch = kind == Kind.ERROR ? 1.1F : 1.75F;
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitch, 0.3F));
   }

   private static List<String> wrap(String text) {
      List<String> lines = new ArrayList<>();
      int font = Theme.getBodyFont();
      // A little spare room: the sized fonts come out a touch wider than measured.
      float room = (WIDTH - PAD * 2 - 14) / TEXT_SCALE;
      StringBuilder line = new StringBuilder();
      for (String word : text.trim().split("\\s+")) {
         if (word.isEmpty()) {
            continue;
         }
         String next = line.isEmpty() ? word : line + " " + word;
         if (!line.isEmpty() && Fonts.getWidth(next, font) > room) {
            lines.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(next);
         }
      }
      if (!line.isEmpty()) {
         lines.add(line.toString());
      }
      return lines;
   }

   /** Draws the notifications down the right-hand side of a screen (GUI pixels), from top, newest first. */
   public static void render(RenderScope scope, int screenWidth, int top) {
      List<Toast> shown;
      long now = System.currentTimeMillis();
      synchronized (TOASTS) {
         TOASTS.removeIf(t -> now - t.start > t.life + FADE_MS);
         if (TOASTS.isEmpty()) {
            return;
         }
         shown = new ArrayList<>(TOASTS);
      }
      int titleFont = Theme.FONT.value;
      int bodyFont = Theme.getBodyFont();
      int titleHeight = (int)(Fonts.getHeight() * TITLE_SCALE);
      int lineHeight = (int)(Fonts.getHeight() * TEXT_SCALE) + 1;
      float y = top;
      for (int i = shown.size() - 1; i >= 0; --i) {
         Toast toast = shown.get(i);
         long age = now - toast.start;
         if (age > toast.life + FADE_MS - 20L) {
            continue;
         }
         float in = Math.min(1.0F, age / (float)SLIDE_MS);
         in = 1.0F - (1.0F - in) * (1.0F - in) * (1.0F - in);
         float out = age > toast.life ? 1.0F - Math.min(1.0F, (age - toast.life) / (float)FADE_MS) : 1.0F;
         int height = PAD * 2 + titleHeight + (toast.lines.isEmpty() ? 0 : 2 + toast.lines.size() * lineHeight - 1);
         int x = screenWidth - 6 - WIDTH + Math.round((1.0F - in) * (WIDTH + 10));
         int cardTop = Math.round(y);
         int accent = switch (toast.kind) {
            case ERROR -> 0xFFFF6B6B;
            case SUCCESS -> 0xFF6BE39A;
            default -> Theme.ACCENT.value;
         };
         scope.drawRoundedRectangle(x, cardTop, WIDTH, height, 5, Theme.withAlpha(0.94F * out, 0xFF10151D));
         scope.drawRoundedRectangle(x + 3, cardTop + 4, 2, height - 8, 1, Theme.withAlpha(out, accent));
         scope.drawText(TITLE_SCALE, toast.title, x + PAD + 4, cardTop + PAD, titleFont, Theme.withAlpha(out, 0xFFE8EEF5));
         int lineY = cardTop + PAD + titleHeight + 2;
         for (String line : toast.lines) {
            scope.drawText(TEXT_SCALE, line, x + PAD + 4, lineY, bodyFont, Theme.withAlpha(out, 0xFFAEB9C7));
            lineY += lineHeight;
         }
         // The ones below slide up as one fades out.
         y += (height + 5) * Math.min(1.0F, out * 1.5F);
      }
   }
}
