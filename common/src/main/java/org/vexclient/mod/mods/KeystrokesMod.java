package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import org.vexclient.common.feature.PlayerFeature;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.impl.features.CombatTracker;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class KeystrokesMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showMouse = Property.bool(true);
   private static final BoolProperty showSpace = Property.bool(false);
   private static final ColorProperty clickBg = Property.color(-3355444);
   private static final ColorProperty clickFg = Property.color(-1);
   private static final IntProperty keyRadius = Property.integer(6).range(0, 12);
   private static final BoolProperty smoothPress = Property.bool(true);
   private static final BoolProperty rgbText = Property.bool(false);
   private static final FloatProperty rgbSpeed = Property.floatProp(1.0F).range(0.1F, 3.0F, 0.1F).unit("×");
   /** How long one trip around the rainbow takes at speed 1. */
   private static final float RGB_CYCLE_MS = 4000.0F;
   private static final ModLayout layout = new ModLayout(78, 54);
   private static final int KEY_SIZE = 24;
   private static final int KEY_SPACING = 3;
   private static final int MOUSE_WIDTH = 38;
   private static final int MOUSE_H = 24;
   private static final int SPACE_H = 19;
   private boolean w;
   private boolean a;
   private boolean s;
   private boolean d;
   private boolean lmb;
   private boolean rmb;
   private boolean space;
   /** How far down each key is drawn (0 = up, 1 = pressed), in the order of the indexes below. */
   private final float[] press = new float[7];
   private long lastFrame;
   private static final int W = 0, A = 1, S = 2, D = 3, SPACE = 4, LMB = 5, RMB = 6;
   /** How quickly a key eases between up and down; about a tenth of a second. */
   private static final float PRESS_RATE = 30.0F;
   private static final float LABEL_SCALE = 0.6F;
   /** How long a mouse button stays lit after a click, so even the quickest click shows. */
   private static final long MIN_CLICK_NANOS = 80_000_000L;

   public KeystrokesMod() {
      super((new ModSpec("Keystrokes", "keystrokes")).description("Displays movement keystrokes").version("v0.2.0").tags("HUD").requires(Providers.feature::player), enabled.named("Enabled"), showMouse.named("Show mouse clicks").description("Show the left and right mouse buttons"), showSpace.named("Show space").description("Show the space bar"), layout.prop(), clickFg.named("Clicked fg").description("Text color of a pressed key"), clickBg.named("Clicked bg").description("Background of a pressed key"), keyRadius.named("Key rounding").description("How rounded each key's corners are"), smoothPress.named("Smooth presses").description("Fade keys in and out when pressed instead of switching instantly"), rgbText.named("RGB text").description("Cycle the key text through the rainbow"), rgbSpeed.named("RGB speed").description("How fast the rainbow moves"));
      layout.renderBackground = false;
   }

   public void tick() {
      this.readKeys();
      this.refreshHeight();
   }

   /** Reads which keys are held. Called every frame too, not just every tick, so short taps aren't missed. */
   private void readKeys() {
      PlayerFeature player = Providers.feature.player();
      this.w = player.isForwardPressed();
      this.a = player.isLeftPressed();
      this.s = player.isBackPressed();
      this.d = player.isRightPressed();
      // A click can go down and up between two frames; the click itself is recorded as it happens,
      // so keep the button lit for a moment after every click.
      this.lmb = player.isAttackPressed() || CombatTracker.clickedWithin(0, MIN_CLICK_NANOS);
      this.rmb = player.isUsePressed() || CombatTracker.clickedWithin(1, MIN_CLICK_NANOS);
      this.space = player.isJumpPressed();
   }

   public void renderHud(RenderScope scope) {
      this.render(scope, true);
   }

   public void renderDummy(RenderScope scope) {
      this.render(scope, false);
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

   private void render(RenderScope scope, boolean live) {
      this.animate(live);
      int yOffset = 0;
      this.renderKey(scope, this.press[W], 'W', 27, yOffset);
      yOffset += 27;
      this.renderKey(scope, this.press[A], 'A', 0, yOffset);
      this.renderKey(scope, this.press[S], 'S', 27, yOffset);
      this.renderKey(scope, this.press[D], 'D', 54, yOffset);
      yOffset += 27;
      if (showSpace.value) {
         this.renderSpaceKey(scope, this.press[SPACE], 0, yOffset);
         yOffset += 22;
      }

      if (showMouse.value) {
         this.renderMouseKey(scope, this.press[LMB], "LMB", 0, yOffset);
         this.renderMouseKey(scope, this.press[RMB], "RMB", 41, yOffset);
      }

   }

   /** Eases each key's press amount (0 = up, 1 = down) toward whether it's held, once per frame. */
   private void animate(boolean live) {
      if (live) {
         this.readKeys();
      }
      boolean[] held = {live && this.w, live && this.a, live && this.s, live && this.d, live && this.space, live && this.lmb, live && this.rmb};
      long now = System.nanoTime();
      float seconds = this.lastFrame == 0L ? 1.0F : Math.min((now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      // With smooth presses off, jump straight there like before.
      float step = smoothPress.value ? 1.0F - (float)Math.exp(-PRESS_RATE * seconds) : 1.0F;
      for (int i = 0; i < held.length; ++i) {
         float target = held[i] ? 1.0F : 0.0F;
         this.press[i] += (target - this.press[i]) * step;
         if (Math.abs(target - this.press[i]) < 0.002F) {
            this.press[i] = target;
         }
      }
   }

   private void renderKey(RenderScope scope, float press, char c, int x, int y) {
      scope.drawRoundedRectangle(x, y, 24, 24, keyRadius.value, mix(layout.bgColor.value, clickBg.value, press));
      drawLabel(scope, String.valueOf(c), x, y, 24, 24, textColor(mix(layout.fgColor.value, clickFg.value, press), x, y));
   }

   private void renderMouseKey(RenderScope scope, float press, String label, int x, int y) {
      scope.drawRoundedRectangle(x, y, 38, 24, keyRadius.value, mix(layout.bgColor.value, clickBg.value, press));
      drawLabel(scope, label, x, y, 38, 24, textColor(mix(layout.fgColor.value, clickFg.value, press), x, y));
   }

   private void renderSpaceKey(RenderScope scope, float press, int x, int y) {
      scope.drawRoundedRectangle(x, y, layout.width, 19, keyRadius.value, mix(layout.bgColor.value, clickBg.value, press));
      int lineY = y + 9;
      scope.drawRectangle(x + (layout.width - 30) / 2, lineY, 30, 1, textColor(mix(layout.fgColor.value, clickFg.value, press), x + layout.width / 2, y));
   }

   /** Draws a key label centred in its key, measured in the chosen font. */
   private static void drawLabel(RenderScope scope, String text, int x, int y, int width, int height, int color) {
      int textWidth = Math.round(Fonts.getWidth(text, layout.font.value) * LABEL_SCALE);
      int textHeight = Math.round(Fonts.getHeight() * LABEL_SCALE);
      scope.drawText(LABEL_SCALE, text, x + (width - textWidth) / 2, y + (height - textHeight) / 2, layout.font.value, color);
   }

   /** Blends two ARGB colors, alpha included: t = 0 gives a, t = 1 gives b. */
   private static int mix(int a, int b, float t) {
      if (t <= 0.0F) {
         return a;
      }
      if (t >= 1.0F) {
         return b;
      }
      int out = 0;
      for (int shift = 0; shift <= 24; shift += 8) {
         int ca = a >>> shift & 255;
         int cb = b >>> shift & 255;
         out |= Math.round(ca + (cb - ca) * t) << shift;
      }
      return out;
   }

   /**
    * The key text color: the chosen one, or with RGB text on, a rainbow color that moves over time.
    * Each key is offset by its position, so the colors sweep across the keys. Keeps the chosen alpha.
    */
   private static int textColor(int color, int x, int y) {
      if (!rgbText.value) {
         return color;
      }
      float cycle = RGB_CYCLE_MS / Math.max(0.1F, rgbSpeed.value);
      float hue = (System.currentTimeMillis() % (long)cycle) / cycle - (x + y) / 160.0F;
      return color & 0xFF000000 | java.awt.Color.HSBtoRGB(hue - (float)Math.floor(hue), 0.75F, 1.0F) & 0xFFFFFF;
   }

   private void refreshHeight() {
      int h = 51;
      if (showSpace.value) {
         h += 22;
      }

      if (showMouse.value) {
         h += 27;
      }

      layout.height = h;
   }
}
