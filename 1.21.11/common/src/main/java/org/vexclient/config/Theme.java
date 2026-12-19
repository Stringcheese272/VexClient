package org.vexclient.config;

import java.util.List;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;

public class Theme {
   public static ConfigManager config;
   public static final ColorProperty BACKGROUND = Property.color(0xD10E1218);
   public static final ColorProperty FOREGROUND = Property.color(0xFFE8EEF5);
   public static final ColorProperty PRIMARY = Property.color(0xB81A2230);
   public static final ColorProperty PRIMARY_FG = Property.color(0xFFD3DEEA);
   public static final ColorProperty ACCENT = Property.color(0xFFA9C4E4);
   public static final ColorProperty ACCENT_FG = Property.color(0xFF0E1520);
   public static final ColorProperty SCROLL = Property.color(0xFFA9C4E4);
   public static final IntProperty BG_RADIUS = Property.integer(12).range(0, 24);
   public static final IntProperty WIDGET_RADIUS = Property.integer(10).range(0, 20);
   public static final SelectProperty FONT = Property.font(0);
   public static final List<Preset> PRESETS = List.of(
      // name, background, foreground, panel, panel text, accent, accent text, scrollbar
      new Preset("Vex", 0xD10E1218, 0xFFE8EEF5, 0xB81A2230, 0xFFD3DEEA, 0xFFA9C4E4, 0xFF0E1520, 0xFFA9C4E4),
      new Preset("Lavender", 0xD113111A, 0xFFEEEAF5, 0xB8221E2C, 0xFFDCD5E8, 0xFFC0A8E6, 0xFF17121F, 0xFFC0A8E6),
      new Preset("Midnight", 0xD10B0E1A, 0xFFE6EAF7, 0xB8161B2E, 0xFFD0D8F0, 0xFF6F8CFF, 0xFF0A0F22, 0xFF6F8CFF),
      new Preset("Rose", 0xD1170F13, 0xFFF5E9EE, 0xB82A1A21, 0xFFE8D3DC, 0xFFF08FB3, 0xFF1E0E14, 0xFFF08FB3),
      new Preset("Mint", 0xD10D1513, 0xFFE8F3EF, 0xB8182621, 0xFFD1E6DE, 0xFF7FE0B8, 0xFF0C1A14, 0xFF7FE0B8),
      new Preset("Sunset", 0xD1171210, 0xFFF6EEE8, 0xB82A201B, 0xFFEADCD1, 0xFFFFA270, 0xFF1F120B, 0xFFFFA270),
      new Preset("Mono", 0xD1121212, 0xFFF0F0F0, 0xB81E1E1E, 0xFFDADADA, 0xFFF0F0F0, 0xFF121212, 0xFFF0F0F0));

   public static void init(ConfigManager parent) {
      config = new ConfigManager(parent, "UI Style");
      // Saved under their old names (so nobody's colors reset); shown as what they color.
      config.property("Background", BACKGROUND, "Panels and screens").label = "Menu background";
      config.property("Foreground", FOREGROUND, "Text").label = "Text";
      config.property("Primary", PRIMARY, "Buttons and cards").label = "Buttons & cards";
      config.property("Primary Foreground", PRIMARY_FG, "Text on buttons and cards").label = "Button text";
      config.property("Accent", ACCENT, "Selected and enabled items").label = "Selected & on";
      config.property("Accent Foreground", ACCENT_FG, "Text on the accent color").label = "Selected text";
      config.property("Scrollbar Color", SCROLL, "The scrollbar's handle").label = "Scrollbar";
      config.property("Background Radius", BG_RADIUS, "Corner rounding of panels");
      config.property("Widget Radius", WIDGET_RADIUS, "Corner rounding of buttons and cards");
      config.property("Font", FONT, "Font of every VexClient screen");
   }

   public static int getBg(boolean hover) {
      return hover ? ACCENT.value : PRIMARY.value;
   }

   public static int getFg(boolean hover) {
      return hover ? ACCENT_FG.value : PRIMARY_FG.value;
   }

   public static int getPanelBg() {
      return BACKGROUND.value;
   }

   public static int getPopupBg() {
      return withAlpha(0.97F, BACKGROUND.value | -16777216);
   }

   public static int getBorder() {
      return withAlpha(0.08F, FOREGROUND.value);
   }

   public static int getMutedFg() {
      return withAlpha(0.65F, FOREGROUND.value);
   }

   public static int getBodyFont() {
      // Body text uses the regular cut of a bold heading font.
      return org.vexclient.ui.resources.Fonts.isBold(FONT.value) ? FONT.value - 1 : FONT.value;
   }

   public static int withAlpha(int alpha, int color) {
      alpha = Math.max(0, Math.min(255, alpha));
      int originalAlpha = color >>> 24 & 255;
      int merged = originalAlpha * alpha / 255;
      return color & 16777215 | merged << 24;
   }

   public static int withAlpha(float alpha, int color) {
      alpha = Math.max(0.0F, Math.min(1.0F, alpha));
      int originalAlpha = color >>> 24 & 255;
      int merged = (int)((float)originalAlpha * alpha);
      return color & 16777215 | merged << 24;
   }

   public static record Preset(String name, int background, int foreground, int primary, int primaryFg, int accent, int accentFg, int scroll) {
      public void apply() {
         Theme.BACKGROUND.value = this.background;
         Theme.FOREGROUND.value = this.foreground;
         Theme.PRIMARY.value = this.primary;
         Theme.PRIMARY_FG.value = this.primaryFg;
         Theme.ACCENT.value = this.accent;
         Theme.ACCENT_FG.value = this.accentFg;
         Theme.SCROLL.value = this.scroll;
      }

      public boolean isActive() {
         return Theme.BACKGROUND.value == this.background && Theme.FOREGROUND.value == this.foreground && Theme.PRIMARY.value == this.primary && Theme.PRIMARY_FG.value == this.primaryFg && Theme.ACCENT.value == this.accent && Theme.ACCENT_FG.value == this.accentFg && Theme.SCROLL.value == this.scroll;
      }
   }
}
