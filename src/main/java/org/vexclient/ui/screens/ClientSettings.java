package org.vexclient.ui.screens;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.AnimationConfig;
import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.NamespaceProperty;
import org.vexclient.config.property.Property;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.components.ColorGrid;
import org.vexclient.ui.components.PropertyList;
import org.vexclient.ui.components.SectionNav;
import org.vexclient.ui.components.ThemePresetCard;
import org.vexclient.ui.elements.ActionButton;
import org.vexclient.ui.elements.Divider;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.resources.Textures;

public class ClientSettings extends PanelScreen {
   private static final int NAV_WIDTH = 170;
   private static final int NAV_GAP = 16;
   private static final int LIST_Y = 58;
   private static final int SECTION_GAP = 22;
   private static final int PRESET_GAP = 10;
   private Section section;

   public ClientSettings() {
      super("Settings", 1);
      this.section = ClientSettings.Section.GENERAL;
   }

   protected void panel() {
      List<SectionNav.Item> items = Stream.of(ClientSettings.Section.values()).map((s) -> new SectionNav.Item(s.icon, s.title)).toList();
      this.draw((new SectionNav("VEX CLIENT", items, this.section.ordinal(), 170, (i) -> {
         this.section = ClientSettings.Section.values()[i];
         this.init();
      })).position(this.contentX, this.contentY + 4));
      int dividerX = this.contentX + 170 + 16;
      this.draw((new Divider(1)).dimensions(1, this.panelHeight).position(dividerX, this.panelY));
      int x = dividerX + 1 + 16 + 4;
      int width = this.contentX + this.contentWidth - x;
      this.draw((new Label(() -> this.section.title, 1.15F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(x, this.contentY + 2));
      this.draw((new Label(() -> this.section.description, 0.66F, Theme::getBodyFont, Theme::getMutedFg)).position(x, this.contentY + 28));
      ActionButton reset = new ActionButton(Textures.ICON_RESET, "Reset", true, this::reset);
      this.draw(reset.position(x + width - reset.width, this.contentY + 4));
      Scroll scroll = (new Scroll(0)).noBackground();
      int listWidth = scrollContentWidth(width);
      switch (this.section.ordinal()) {
         case 0 -> PropertyList.draw(scroll, getGeneralProperties(), Set.of(), listWidth, 0);
         case 1 -> this.drawUiStyle(scroll, listWidth);
         case 2 -> drawAnimations(scroll, listWidth);
      }

      this.draw(scroll.dimensions(scrollWidth(width), this.contentHeight - 58).position(x, this.contentY + 58));
   }

   private void drawUiStyle(Scroll scroll, int width) {
      Map<String, Property> properties = Theme.config.getProperties();
      int y = PropertyList.drawSection(scroll, "Presets", 0) + 10;
      int columns = Math.max(1, Math.min(Theme.PRESETS.size(), (width + 10) / 110));
      int rows = (Theme.PRESETS.size() + columns - 1) / columns;
      int cardWidth = (width - 10 * (columns - 1)) / columns;

      for(int i = 0; i < Theme.PRESETS.size(); ++i) {
         scroll.draw((new ThemePresetCard((Theme.Preset)Theme.PRESETS.get(i), cardWidth, this::init)).position(i % columns * (cardWidth + 10), y + i / columns * 102));
      }

      y += rows * 92 + (rows - 1) * 10 + 22;
      y = PropertyList.drawSection(scroll, "Colors", y) + 10;
      y = ColorGrid.draw(scroll, properties, width, y) + 22;
      y = PropertyList.drawSection(scroll, "Shape & type", y) + 4;
      PropertyList.draw(scroll, properties, getNames(properties, (p) -> p instanceof ColorProperty), width, y);
   }

   private static void drawAnimations(Scroll scroll, int width) {
      int y = 0;

      for(AnimationConfig animation : AnimationConfig.ALL) {
         y = PropertyList.drawSection(scroll, animation.name, y) + 4;
         y = PropertyList.draw(scroll, animation.getProperties(), Set.of(), width, y) + 22;
      }

   }

   private static Map<String, Property> getGeneralProperties() {
      return (Map)Config.config.getProperties().entrySet().stream().filter((e) -> !(e.getValue() instanceof NamespaceProperty)).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
   }

   private static Set<String> getNames(Map<String, Property> properties, Predicate<Property> filter) {
      return (Set)properties.entrySet().stream().filter((e) -> filter.test((Property)e.getValue())).map(Map.Entry::getKey).collect(Collectors.toSet());
   }

   private void reset() {
      Map var10000;
      switch (this.section.ordinal()) {
         case 0 -> var10000 = getGeneralProperties();
         case 1 -> var10000 = Theme.config.getProperties();
         case 2 -> var10000 = AnimationConfig.config.getProperties();
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      Map<String, Property> properties = var10000;
      properties.values().forEach(Property::reset);
      this.init();
   }

   private static enum Section {
      GENERAL("General", "Title screen and general options", Textures.ICON_SLIDERS),
      UI_STYLE("UI Style", "Colors, corners and font for every VexClient screen", Textures.ICON_PALETTE),
      ANIMATIONS("Animations", "How long menu animations take, and their easing", Textures.ICON_ANIMATIONS);

      final String title;
      final String description;
      final IdentifierRef icon;

      private Section(String title, String description, IdentifierRef icon) {
         this.title = title;
         this.description = description;
         this.icon = icon;
      }

      // $FF: synthetic method
      private static Section[] $values() {
         return new Section[]{GENERAL, UI_STYLE, ANIMATIONS};
      }
   }
}
