package org.vexclient.ui.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.vexclient.config.AnimationConfig;
import org.vexclient.config.Theme;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModManager;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.anim.SlideFade;
import org.vexclient.ui.components.VexModule;
import org.vexclient.ui.components.inputs.SearchInput;
import org.vexclient.ui.elements.AnimationStagger;
import org.vexclient.ui.elements.ChipGroup;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.resources.Fonts;

public class ModMenu extends PanelScreen {
   private static final String ALL = "All";
   private static final int COLUMNS = 3;
   private static final int CARD_GAP = 10;
   private String category = "All";
   private String query = "";
   private Scroll scroll;
   private int gridWidth;

   public ModMenu() {
      super("Mod Menu", 0);
   }

   protected void panel() {
      this.query = "";
      this.gridWidth = scrollContentWidth(this.contentWidth);
      this.draw((new Label(() -> "Mods", 1.15F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(this.contentX, this.contentY + 2));
      this.draw((new Label(this::getEnabledSummary, 0.66F, Theme::getBodyFont, Theme::getMutedFg)).position(this.contentX, this.contentY + 28));
      SearchInput search = new SearchInput("Search mods", (text) -> {
         this.query = text;
         this.refresh(false);
      });
      this.draw(search.position(this.contentX + this.contentWidth - search.width, this.contentY + 2));
      int chipsY = this.contentY + 56;
      ChipGroup categories = new ChipGroup(getCategories(), this.category, (selected) -> {
         this.category = selected;
         this.refresh(false);
      });
      this.draw(categories.position(this.contentX, chipsY));
      int scrollY = chipsY + categories.height + 14;
      this.scroll = (new Scroll(0)).noBackground();
      this.scroll.dimensions(scrollWidth(this.contentWidth), this.panelY + this.panelHeight - 12 - scrollY);
      this.refresh(true);
      this.draw(this.scroll.position(this.contentX, scrollY));
   }

   private void refresh(boolean animate) {
      this.scroll.clear();
      // The All tab lists mods A-Z; category tabs keep their own order.
      java.util.stream.Stream<Mod> matching = ModManager.MODS.stream().filter(this::matches);
      if (this.category.equals("All")) {
         matching = matching.sorted(java.util.Comparator.comparing(Mod::getName, String.CASE_INSENSITIVE_ORDER));
      }
      List<Mod> mods = matching.toList();
      if (mods.isEmpty()) {
         String message = "No mods match “" + this.query + "”";
         float scale = 0.7F;
         int x = (this.gridWidth - (int)((float)Fonts.getWidth(message, Theme.getBodyFont()) * scale)) / 2;
         this.scroll.draw((new Label(() -> message, scale, Theme::getBodyFont, Theme::getMutedFg)).position(x, 60));
      } else {
         int cardWidth = (this.gridWidth - 20) / 3;
         AnimationStagger grid = new AnimationStagger(AnimationConfig.modMenu);

         for(int i = 0; i < mods.size(); ++i) {
            int col = i % 3;
            int row = i / 3;
            VexModule card = new VexModule((Mod)mods.get(i), cardWidth);
            card.position((cardWidth + 10) * col, 86 * row);
            if (animate) {
               card.animation(new SlideFade(AnimationConfig.modMenu, -12));
            }

            grid.draw(card);
         }

         this.scroll.draw(grid);
      }
   }

   private boolean matches(Mod mod) {
      if (!this.category.equals("All") && !List.of(mod.getTags()).contains(this.category)) {
         return false;
      } else {
         String q = this.query.trim().toLowerCase(Locale.ROOT);
         if (q.isEmpty()) {
            return true;
         } else {
            String description = mod.getDescription() == null ? "" : mod.getDescription();
            return mod.getName().toLowerCase(Locale.ROOT).contains(q) || description.toLowerCase(Locale.ROOT).contains(q);
         }
      }
   }

   private static List<String> getCategories() {
      List<String> categories = new ArrayList();
      categories.add("All");

      for(Mod mod : ModManager.MODS) {
         for(String tag : mod.getTags()) {
            if (!categories.contains(tag)) {
               categories.add(tag);
            }
         }
      }

      return categories;
   }

   private String getEnabledSummary() {
      long enabled = ModManager.MODS.stream().filter(Mod::isEnabled).count();
      return enabled + " of " + ModManager.MODS.size() + " enabled";
   }
}
