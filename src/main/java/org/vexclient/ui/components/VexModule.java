package org.vexclient.ui.components;

import org.vexclient.common.provider.Providers;
import org.vexclient.config.Theme;
import org.vexclient.mod.Favorites;
import org.vexclient.mod.Mod;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.components.inputs.Toggle;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;
import org.vexclient.ui.screens.ModSettings;

public class VexModule extends Element {
   public static final int HEIGHT = 76;
   private static final int PADDING = 12;
   private static final int ICON_TILE = 44;
   private static final int ICON = 22;
   private static final int SETTINGS = 32;
   private static final int SETTINGS_ICON = 17;
   private static final int GAP = 12;
   private static final float NAME_SCALE = 0.74F;
   private static final float DESCRIPTION_SCALE = 0.64F;
   /** The favorite star in the top-right corner. */
   private static final int STAR = 13;
   private static final int STAR_HIT = 22;
   private static final int FAVORITE_COLOR = 0xFFFFC53D;
   private final Mod mod;
   private final Runnable onFavorite;

   public VexModule(Mod mod, int width) {
      this(mod, width, () -> {});
   }

   /** onFavorite runs after the mod is starred or unstarred, so the list can re-sort. */
   public VexModule(Mod mod, int width, Runnable onFavorite) {
      this.mod = mod;
      this.onFavorite = onFavorite;
      this.width = width;
      this.height = 76;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      boolean enabled = this.mod.isEnabled();
      boolean settingsHovered = ctx.isHovering(this.getSettingsX(), this.getSettingsY(), 32, 32);
      boolean starHovered = ctx.isHovering(this.getStarHitX(), 0, STAR_HIT, STAR_HIT);
      boolean hovered = ctx.isHovering() && !settingsHovered && !starHovered;
      int border = enabled ? Theme.withAlpha(hovered ? 0.7F : 0.4F, Theme.ACCENT.value) : Theme.withAlpha(hovered ? 0.22F : 0.06F, Theme.FOREGROUND.value);
      renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.PRIMARY.value, border);
      if (enabled) {
         renderScope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.06F, Theme.ACCENT.value));
      }

      int tileY = (this.height - 44) / 2;
      renderScope.drawRoundedRectangle(12, tileY, 44, 44, Theme.WIDGET_RADIUS.value, enabled ? Theme.withAlpha(0.18F, Theme.ACCENT.value) : Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
      renderScope.drawTexture(this.mod.getIconTexture(), 23, tileY + 11, 0.0F, 0.0F, 22, 22, Theme.PRIMARY_FG.value);
      int textX = 68;
      int textWidth = this.getSettingsX() - 12 - textX;
      int nameHeight = (int)((float)Fonts.getHeight() * 0.74F);
      int descriptionHeight = (int)((float)Fonts.getHeight() * 0.64F);
      int nameY = (this.height - nameHeight - 5 - descriptionHeight) / 2;
      renderScope.drawText(0.74F, Fonts.ellipsize(this.mod.getName(), Theme.FONT.value, 0.74F, textWidth), textX, nameY, Theme.FONT.value, Theme.FOREGROUND.value);
      String description = this.mod.getDescription() == null ? "" : this.mod.getDescription();
      renderScope.drawText(0.64F, Fonts.ellipsize(description, Theme.getBodyFont(), 0.64F, textWidth), textX, nameY + nameHeight + 5, Theme.getBodyFont(), Theme.getMutedFg());
      if (settingsHovered) {
         renderScope.drawRoundedRectangle(this.getSettingsX(), this.getSettingsY(), 32, 32, Theme.WIDGET_RADIUS.value, Theme.withAlpha(0.08F, Theme.FOREGROUND.value));
      }

      int settingsIconOffset = 7;
      renderScope.drawTexture(Textures.ICON_SETTINGS, this.getSettingsX() + settingsIconOffset, this.getSettingsY() + settingsIconOffset, 0.0F, 0.0F, 17, 17, settingsHovered ? Theme.ACCENT.value : Theme.getMutedFg());
      Toggle.drawSwitch(renderScope, this.getSwitchX(), (this.height - 24) / 2, enabled);
      boolean favorite = Favorites.isFavorite(this.mod);
      int starColor = favorite ? FAVORITE_COLOR : (starHovered ? Theme.FOREGROUND.value : Theme.withAlpha(ctx.isHovering() ? 0.45F : 0.2F, Theme.FOREGROUND.value));
      renderScope.drawTexture(favorite ? Textures.ICON_STAR_FILLED : Textures.ICON_STAR, this.width - 8 - STAR, 7, 0.0F, 0.0F, STAR, STAR, starColor);
   }

   public void click(int mouseX, int mouseY) {
      boolean settingsClicked = mouseX >= this.getSettingsX() && mouseX <= this.getSettingsX() + 32 && mouseY >= this.getSettingsY() && mouseY <= this.getSettingsY() + 32;
      boolean starClicked = mouseX >= this.getStarHitX() && mouseY <= STAR_HIT;
      playClickSound();
      if (starClicked) {
         Favorites.toggle(this.mod);
         this.onFavorite.run();
      } else if (settingsClicked) {
         Providers.vex.getClient().setScreen((VexScreen)(new ModSettings(this.mod)));
      } else {
         this.mod.setEnabled(!this.mod.isEnabled());
      }

   }

   private int getStarHitX() {
      return this.width - STAR_HIT - 2;
   }

   private int getSwitchX() {
      return this.width - 12 - 42;
   }

   private int getSettingsX() {
      return this.getSwitchX() - 8 - 32;
   }

   private int getSettingsY() {
      return (this.height - 32) / 2;
   }
}
