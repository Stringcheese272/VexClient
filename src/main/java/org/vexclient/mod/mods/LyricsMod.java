package org.vexclient.mod.mods;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.media.Lyrics;
import org.vexclient.media.MediaSession;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.resources.Fonts;

/**
 * Lyrics of the song that's playing, floating in the world: each line appears in front of you as
 * it's sung, types itself out, stays where it appeared, and fades once the next line comes.
 */
public class LyricsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty font = Property.font(0);
   private static final ColorProperty color = Property.color(0xFFFFF1C9);
   private static final BoolProperty shadow = Property.bool(true);
   private static final ColorProperty background = Property.color(0x00000000);
   private static final FloatProperty size = Property.floatProp(1.4F).range(0.25F, 4.0F, 0.05F);
   private static final FloatProperty distance = Property.floatProp(18.0F).range(3.0F, 50.0F, 0.5F);
   private static final FloatProperty height = Property.floatProp(0.0F).range(-5.0F, 5.0F, 0.1F);
   private static final IntProperty width = Property.integer(150).range(60, 400, 10);
   private static final SelectProperty placement = Property.select(0, "Scatter", "Center", "Follow view");
   private static final BoolProperty drift = Property.bool(true);
   private static final BoolProperty typewriter = Property.bool(true);
   private static final IntProperty typeSpeed = Property.integer(28).range(5, 120, 1);
   private static final FloatProperty linger = Property.floatProp(2.5F).range(0.0F, 10.0F, 0.5F);
   private static final IntProperty maxLines = Property.integer(3).range(1, 6);
   private static final BoolProperty throughWalls = Property.bool(true);
   private static final BoolProperty songName = Property.bool(false);
   private static final FloatProperty offset = Property.floatProp(0.0F).range(-3.0F, 3.0F, 0.1F);

   private static final float BASE_SCALE = 0.025F;
   public static final int FULL_BRIGHT = 15728880;
   private static final long FADE_IN_MS = 180L;
   private static final long SONG_NAME_MS = 3500L;

   /** A line shown in the world. */
   private static final class Shown {
      final String text;
      Vec3 at;
      final long start;
      final int number;
      long moved = System.nanoTime();
      long end = Long.MAX_VALUE;

      Shown(String text, Vec3 at, long start, int number) {
         this.text = text;
         this.at = at;
         this.start = start;
         this.number = number;
      }
   }

   private static final ArrayDeque<Shown> SHOWN = new ArrayDeque<>();
   private static String song = "";
   private static int lastIndex = -2;
   private static int counter;

   public LyricsMod() {
      super((new ModSpec("Lyrics", "lyrics")).description("Shows the lyrics of the song you're playing, floating in the world").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         font.named("Font").description("Font of the lyrics"),
         color.named("Text color").description("Color of the lyrics"),
         shadow.named("Shadow").description("Drop shadow under the lyrics"),
         background.named("Background").description("Box behind each line; raise its opacity to see it"),
         size.named("Size").description("How big the lyrics are"),
         distance.named("Distance").description("How many blocks in front of you a line appears"),
         height.named("Height").description("Moves the lines up (+) or down (-), in blocks"),
         width.named("Line width").description("How wide a line gets before wrapping"),
         placement.named("Placement").description("Scatter: lines take turns left and right of your view and stay there. Center: straight ahead, staying put. Follow view: glides along with your camera"),
         drift.named("Drift away").description("Old lines float up as they fade"),
         typewriter.named("Typewriter").description("Type each line out letter by letter"),
         typeSpeed.named("Typing speed").description("Letters per second"),
         linger.named("Linger").description("Seconds a line stays, fading, after the next one starts"),
         maxLines.named("Lines shown").description("How many recent lines can be on screen at once"),
         throughWalls.named("Through blocks").description("See the lyrics through blocks"),
         songName.named("Song name").description("Show the song's name when it starts"),
         offset.named("Timing").description("Move the lyrics earlier (-) or later (+), in seconds"));
   }

   /** Ends every line on screen: they fade out from now. */
   private static void endAll(long now) {
      for (Shown s : SHOWN) {
         if (s.end > now) {
            s.end = now;
         }
      }
   }

   private static Style style() {
      if (font.value <= 0) {
         return Style.EMPTY;
      }
      // A finely rasterized cut, since world text is often drawn big.
      Identifier id = (Identifier)(Object)Fonts.getSizedFont(font.value, 4.0F);
      return Style.EMPTY.withFont(new FontDescription.Resource(id));
   }

   private static Vec3 look() {
      Entity viewer = Minecraft.getInstance().getCameraEntity();
      return viewer != null ? viewer.getViewVector(1.0F) : new Vec3(0.0, 0.0, 1.0);
   }

   /** Where a line appears: in front of you, and when scattering, off to one side and at a varied height. */
   private static Vec3 spot(Vec3 camera, int number) {
      Vec3 look = look();
      double d = distance.value;
      double side = 0.0;
      double up = 0.9 * d / 18.0;
      if (placement.value == 0) {
         side = (number % 2 == 1 ? -1 : 1) * 4.5 * d / 18.0;
         up = number % 3 == 0 ? 2.5 : (number % 2 == 1 ? 0.8 : 1.8);
         up *= d / 18.0;
      }
      double flat = Math.sqrt(look.x * look.x + look.z * look.z);
      double rx = flat > 1.0E-4 ? look.z / flat : 1.0;
      double rz = flat > 1.0E-4 ? -look.x / flat : 0.0;
      return camera.add(look.scale(d)).add(rx * side, up + height.value, rz * side);
   }

   /** How big a line is drawn: further lines get bigger so they stay readable. */
   private static float scaleAt(double dist) {
      return BASE_SCALE * size.value * (float)Math.pow(Math.max(4.0, dist) / 4.0, 0.85);
   }

   /** Follows the song: starts a new line when one is sung, ends lines on pauses and song changes. */
   private static void follow(Vec3 camera, long now) {
      MediaSession.Track track = MediaSession.current();
      if (track == null) {
         endAll(now);
         song = "";
         lastIndex = -2;
         return;
      }
      String key = track.artist() + "\n" + track.title();
      if (!key.equals(song)) {
         song = key;
         lastIndex = -2;
         endAll(now);
         if (songName.value) {
            Shown name = new Shown("♪ " + track.title() + (track.artist().isBlank() ? "" : " — " + track.artist()), spot(camera, ++counter), now, counter);
            name.end = now + SONG_NAME_MS;
            SHOWN.add(name);
         }
      }
      List<Lyrics.Line> lines = Lyrics.lines(track);
      if (lines == null || lines.isEmpty()) {
         return;
      }
      int index = Lyrics.lineAt(lines, track.position() + Math.round(offset.value * 1000.0F));
      if (index == lastIndex) {
         return;
      }
      lastIndex = index;
      endAll(now);
      if (index >= 0 && track.playing()) {
         String text = lines.get(index).text();
         if (!text.isBlank()) {
            counter++;
            SHOWN.add(new Shown(text, spot(camera, counter), now, counter));
         }
      }
   }

   /** Splits a line into rows no wider than the line width, at spaces. */
   private static List<String> wrap(Font f, String text, Style style) {
      List<String> rows = new ArrayList<>();
      StringBuilder row = new StringBuilder();
      for (String word : text.split(" ")) {
         String tryRow = row.length() == 0 ? word : row + " " + word;
         if (row.length() > 0 && f.width(Component.literal(tryRow).withStyle(style)) > width.value) {
            rows.add(row.toString());
            row.setLength(0);
            row.append(word);
         } else {
            row.setLength(0);
            row.append(tryRow);
         }
      }
      if (row.length() > 0) {
         rows.add(row.toString());
      }
      return rows;
   }

   /** One text draw; the pose is relative to the camera. */
   public interface Sink {
      void text(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int color, int back);
   }

   /** Called while the world's entities are drawn; the pose is relative to the camera. */
   public static void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 camera, Quaternionf orientation) {
      draw(pose, camera, orientation, (p, x, y, t, sh, m, c, b) -> collector.submitText(p, x, y, t, sh, m, FULL_BRIGHT, c, b, 0));
   }

   /** Lays out every visible lyric line and hands each row to the sink. */
   public static void draw(PoseStack pose, Vec3 camera, Quaternionf orientation, Sink sink) {
      if (!enabled.value) {
         SHOWN.clear();
         song = "";
         lastIndex = -2;
         return;
      }
      long now = System.currentTimeMillis();
      follow(camera, now);
      long lingerMs = Math.round(linger.value * 1000.0F);
      SHOWN.removeIf(s -> s.end != Long.MAX_VALUE && now > s.end + lingerMs);
      while (SHOWN.size() > maxLines.value) {
         SHOWN.pollFirst();
      }
      if (SHOWN.isEmpty()) {
         return;
      }
      Font f = Minecraft.getInstance().font;
      Style style = style();
      Font.DisplayMode mode = throughWalls.value ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;
      Iterator<Shown> it = SHOWN.iterator();
      while (it.hasNext()) {
         Shown s = it.next();
         float alpha = Math.min(1.0F, (now - s.start) / (float)FADE_IN_MS);
         if (now > s.end) {
            alpha *= lingerMs <= 0 ? 0.0F : 1.0F - (now - s.end) / (float)lingerMs;
         }
         if (alpha < 0.05F) {
            continue;
         }
         int shownChars = typewriter.value ? (int)((now - s.start) * typeSpeed.value / 1000L) : Integer.MAX_VALUE;
         List<String> rows = wrap(f, s.text, style);
         if (placement.value == 2 && now <= s.end) {
            // Glide toward the spot in front of the view rather than snapping to it.
            long nano = System.nanoTime();
            double dt = Math.min(0.1, (nano - s.moved) / 1.0E9);
            s.moved = nano;
            double k = 1.0 - Math.exp(-dt * 7.0);
            Vec3 target = spot(camera, s.number);
            s.at = s.at.add(target.subtract(s.at).scale(k));
         }
         Vec3 at = s.at;
         double dist = at.distanceTo(camera);
         float scale = scaleAt(dist);
         float rise = 0.0F;
         if (drift.value && now > s.end && lingerMs > 0) {
            float t = Math.min(1.0F, (now - s.end) / (float)lingerMs);
            rise = t * t * 1.2F * scale / BASE_SCALE;
         }
         pose.pushPose();
         pose.translate((float)(at.x - camera.x), (float)(at.y - camera.y + rise * 0.4F), (float)(at.z - camera.z));
         pose.mulPose(orientation);
         pose.scale(scale, -scale, scale);
         int textColor = Math.round((color.value >>> 24) * alpha) << 24 | (color.value & 0xFFFFFF);
         int backColor = Math.round((background.value >>> 24) * alpha) << 24 | (background.value & 0xFFFFFF);
         float lineHeight = f.lineHeight + 1.0F;
         float y = -rows.size() * lineHeight / 2.0F;
         int left = shownChars;
         for (String row : rows) {
            if (left <= 0) {
               break;
            }
            float rowWidth = f.width(Component.literal(row).withStyle(style));
            String part = left >= row.length() ? row : row.substring(0, left);
            left -= row.length() + 1;
            // Centered on the whole row, so the letters don't slide while it types out.
            FormattedCharSequence seq = Component.literal(part).withStyle(style).getVisualOrderText();
            sink.text(pose, -rowWidth / 2.0F, y, seq, shadow.value, mode, textColor, backColor);
            if (mode == Font.DisplayMode.SEE_THROUGH) {
               // Like name tags: a normal copy on top fills the depth buffer, so water and glass
               // drawn later can't paint over the see-through text.
               sink.text(pose, -rowWidth / 2.0F, y, seq, shadow.value, Font.DisplayMode.NORMAL, textColor, 0);
            }
            y += lineHeight;
         }
         pose.popPose();
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
      if (!e) {
         SHOWN.clear();
      }
   }
}
