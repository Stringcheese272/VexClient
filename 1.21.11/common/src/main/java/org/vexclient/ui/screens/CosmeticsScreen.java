package org.vexclient.ui.screens;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import org.vexclient.client.Browser;
import org.vexclient.client.ServiceClient;
import org.vexclient.client.player.VexPlayer;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.impl.cosmetics.CosmeticModels;
import org.vexclient.impl.ui.PlayerPreview;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.components.Sidebar;
import org.vexclient.ui.components.inputs.SearchInput;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.Toasts;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/**
 * The Locker: every cosmetic (headwear, wings, pets, capes), sorted into categories, with a live preview of
 * your character wearing the one you pick. Free items are everyone's; the rest are bought with coins
 * right here. What you wear shows on your character for every VexClient user.
 */
public class CosmeticsScreen extends PanelScreen {
   private static final int GAP = 14;
   private static final int NAV_WIDTH = 168;
   private static final int TOP_BAR = 36;
   private static final int GOLD = 0xFFFFC531;
   private static final String[] SORTS = {"A-Z", "Z-A"};
   /** The colours offered for items that can be coloured (bows). */
   private static final int[] SWATCHES = {
      0x1C1C20, 0xF3E3EF, 0xFFFFFF, 0x9AA0A8, 0xD62839, 0xFF2D8A, 0xFF8FC0, 0xFF8A2A,
      0xFFD23F, 0x8BE04E, 0x2E9E4F, 0x2EC4B6, 0x4FB3FF, 0x2F5FD0, 0x8A4FFF, 0x7A4A2A};

   private static JsonNode data;
   private static String status = "";
   private static boolean statusIsError;
   private static boolean busy;
   /** Why the locker couldn't be loaded; shown instead of trying again in a loop. */
   private static String loadError;
   private static String category = "All";
   private static String query = "";
   private static int sort;
   private static String selected = "";
   private static float yaw = 160.0F;
   /** A buy button pressed once: pressing it again within a few seconds buys. */
   private static String armed = "";
   private static long armedAt;
   /** The item whose colour picker is open (its palette button was pressed), or "". */
   private static String pickerFor = "";
   /** Colours picked here (RGB), by item: saved for items you own, only tried on for the rest. */
   private static final Map<String, Integer> pickedColours = new java.util.HashMap<>();

   private Scroll grid;
   private int gridWidth;

   public CosmeticsScreen() {
      super("Locker", Sidebar.COSMETICS);
   }

   /** New cosmetics arrived from the website: if the Locker is open, fetch its list again and redraw. */
   public static void cosmeticsChanged() {
      if (org.vexclient.impl.ui.Screens.current() instanceof org.vexclient.impl.ui.VexScreenFabric f && f.screen instanceof CosmeticsScreen locker) {
         locker.load();
      }
   }

   public static CosmeticsScreen open() {
      data = null;
      loadError = null;
      status = "";
      query = "";
      return new CosmeticsScreen();
   }

   // ---------- Layout ----------

   // The Locker is wider than the other menus: room for more cards and a bigger preview.
   @Override
   protected int maxPanelWidth() {
      return 1180;
   }

   @Override
   protected int panelMargin() {
      return 16;
   }

   protected void panel() {
      int x = this.contentX;
      int top = this.contentY;
      int height = this.contentHeight;
      int previewWidth = Math.max(210, Math.min(340, this.contentWidth * 3 / 10));
      int middleX = x + NAV_WIDTH + GAP;
      int middleWidth = this.contentWidth - NAV_WIDTH - previewWidth - GAP * 2;
      int previewX = middleX + middleWidth + GAP;

      // Left: title, categories, coins and the shop.
      this.draw((new Label(() -> "Locker", 1.15F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(x, top + 2));
      int shopY = top + height - ShopButton.HEIGHT - 12;
      int navY = top + 40;
      List<String> names = categories();
      int navRoom = shopY - CoinsPill.HEIGHT - 16 - navY;
      int rowHeight = Math.max(22, Math.min(CategoryRow.HEIGHT, navRoom / names.size() - 4));
      for (String name : names) {
         this.draw(new CategoryRow(name, rowHeight).position(x, navY));
         navY += rowHeight + 4;
      }
      this.draw(new ShopButton().dimensions(NAV_WIDTH, ShopButton.HEIGHT).position(x, shopY));
      this.draw(new CoinsPill().dimensions(NAV_WIDTH, CoinsPill.HEIGHT).position(x, shopY - CoinsPill.HEIGHT - 8));

      // Middle: search, sort and the grid.
      SortButton sortButton = new SortButton();
      SearchInput search = new SearchInput("Search the locker", (text) -> {
         query = text;
         this.fillGrid();
      });
      search.width = middleWidth - sortButton.width - 8;
      search.height = TOP_BAR;
      search.setText(query);
      this.draw(search.position(middleX, top));
      this.draw(sortButton.position(middleX + middleWidth - sortButton.width, top));
      int gridY = top + TOP_BAR + 12;
      this.grid = (new Scroll(0)).noBackground();
      this.grid.dimensions(scrollWidth(middleWidth), top + height - 12 - gridY);
      this.gridWidth = scrollContentWidth(middleWidth);
      this.draw(this.grid.position(middleX, gridY));
      this.fillGrid();

      // Right: the preview and what you can do with the selected item.
      this.draw(new Preview().dimensions(previewWidth, height - 12).position(previewX, top));
   }

   /** Where the grid was scrolled to, put back once after the next rebuild (so equipping doesn't jump to the top). */
   private static double restoreScroll = -1.0;

   private void keepScroll() {
      if (this.grid != null) {
         restoreScroll = this.grid.position();
      }
   }

   /** The item's name, from the locker data, or null. */
   private String nameOf(String id) {
      if (id == null || data == null) {
         return null;
      }
      for (JsonNode item : allItems()) {
         if (id.equals(item.path("id").asText())) {
            String name = item.path("name").asText("");
            return name.isEmpty() ? null : name;
         }
      }
      return null;
   }

   private void fillGrid() {
      if (this.grid == null) {
         return;
      }
      this.grid.clear();
      if (!ServiceClient.isConnected()) {
         this.grid.draw((new Label(() -> "Not connected to VexClient right now. The locker needs a connection; try again in a moment.", 0.62F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
         return;
      }
      if (data == null && loadError != null) {
         String why = loadError;
         this.grid.draw((new Label(() -> "Couldn't open your locker: " + why, 0.62F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
         return;
      }
      if (data == null) {
         this.grid.draw((new Label(() -> "Opening your locker...", 0.62F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
         this.load();
         return;
      }
      List<JsonNode> items = this.visibleItems();
      if (items.isEmpty()) {
         String why = query.isBlank() ? "Nothing here yet." : "Nothing matches \"" + query + "\".";
         this.grid.draw((new Label(() -> why, 0.62F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
         return;
      }
      int columns = Math.max(1, (this.gridWidth + GAP) / (132 + GAP));
      int cardWidth = (this.gridWidth - GAP * (columns - 1)) / columns;
      int cardHeight = cardWidth * 5 / 4 + 26;
      for (int i = 0; i < items.size(); ++i) {
         this.grid.draw(new ItemCard(items.get(i), cardWidth, cardHeight).position(i % columns * (cardWidth + GAP), i / columns * (cardHeight + GAP)));
      }
      if (restoreScroll >= 0.0) {
         this.grid.jumpTo(restoreScroll);
         restoreScroll = -1.0;
      }
   }

   // ---------- Data ----------

   private static List<JsonNode> allItems() {
      List<JsonNode> items = new ArrayList<>();
      if (data != null) {
         data.path("items").forEach(items::add);
         data.path("capes").forEach(items::add);
      }
      return items;
   }

   /** "hat", "wings", "pet" or "cape" (capes came before kinds, so they have none). */
   private static String kindOf(JsonNode item) {
      return item == null ? "" : item.path("kind").asText("cape");
   }

   private static List<String> categories() {
      return List.of("All", "Headwear", "Wings", "Pets", "Capes", "Owned", "Vex+");
   }

   private static Predicate<JsonNode> inCategory(String name) {
      return switch (name) {
         case "Headwear" -> (item) -> kindOf(item).equals("hat");
         case "Wings" -> (item) -> kindOf(item).equals("wings");
         case "Pets" -> (item) -> kindOf(item).equals("pet");
         case "Capes" -> (item) -> kindOf(item).equals("cape");
         case "Owned" -> (item) -> item.path("unlocked").asBoolean();
         case "Vex+" -> (item) -> item.path("vexPlus").asBoolean();
         default -> (item) -> true;
      };
   }

   private List<JsonNode> visibleItems() {
      String q = query.trim().toLowerCase(Locale.ROOT);
      Comparator<JsonNode> byName = Comparator.comparing((JsonNode item) -> item.path("name").asText().toLowerCase(Locale.ROOT));
      // What you own comes first in every tab, then the rest, each part in the chosen order.
      Comparator<JsonNode> order = Comparator.comparing((JsonNode item) -> !item.path("unlocked").asBoolean())
         .thenComparing(sort == 1 ? byName.reversed() : byName);
      return allItems().stream()
         .filter(inCategory(category))
         .filter((item) -> q.isEmpty() || item.path("name").asText().toLowerCase(Locale.ROOT).contains(q) || item.path("description").asText().toLowerCase(Locale.ROOT).contains(q))
         .sorted(order)
         .toList();
   }

   private static JsonNode find(String id) {
      for (JsonNode item : allItems()) {
         if (item.path("id").asText().equals(id)) {
            return item;
         }
      }
      return null;
   }

   /** What you wear in a slot ("cape", "hat", "wings", "pet", "pet2"), or "" (the id alone, without a colour). */
   private static String equipped(String slot) {
      if (data == null) {
         return "";
      }
      JsonNode outfit = data.path("outfit");
      String id = outfit.has(slot) ? outfit.path(slot).asText("") : "cape".equals(slot) ? data.path("equipped").asText("") : "";
      int hash = id.indexOf('#');
      return hash < 0 ? id : id.substring(0, hash);
   }

   /** Whether an item's colour can be picked. */
   private static boolean colourable(JsonNode item) {
      return item != null && item.path("colorable").asBoolean();
   }

   /** The colour picked for an item (RGB): here, else saved on the server; -1 for its own colour. */
   private static int colourOf(JsonNode item) {
      if (!colourable(item)) {
         return -1;
      }
      Integer picked = pickedColours.get(item.path("id").asText());
      if (picked != null) {
         return picked;
      }
      String hex = item.path("color").asText("");
      return hex.matches("[0-9a-f]{6}") ? Integer.parseInt(hex, 16) : -1;
   }

   /** An id as it's drawn: with its colour, if one was picked ("hat_hair_bow#ff4fa0"). */
   private static String look(String id) {
      return id == null || id.isEmpty() ? id : CosmeticModels.withColour(id, colourOf(find(id)));
   }

   private static boolean isEquipped(JsonNode item) {
      if (item == null) {
         return false;
      }
      String id = item.path("id").asText();
      if (kindOf(item).equals("pet")) {
         return id.equals(equipped("pet")) || id.equals(equipped("pet2"));
      }
      return !id.isEmpty() && id.equals(equipped(kindOf(item)));
   }

   /** The shoulder slot a pet sits in ("pet" left, "pet2" right), or "" if it's not on. */
   private static String petSlotOf(String id) {
      return id.equals(equipped("pet")) ? "pet" : id.equals(equipped("pet2")) ? "pet2" : "";
   }

   private static long coins() {
      return data == null ? 0L : data.path("coins").asLong();
   }

   /** The item shown in the preview: what you picked, else what you're wearing, else the first one. */
   private static JsonNode selectedItem() {
      JsonNode item = find(selected);
      for (String slot : new String[]{"hat", "wings", "pet", "pet2", "cape"}) {
         if (item == null) {
            item = find(equipped(slot));
         }
      }
      if (item == null) {
         List<JsonNode> all = allItems();
         item = all.isEmpty() ? null : all.get(0);
      }
      return item;
   }

   /** The server says this player's coins, locker or outfit changed somewhere else (the launcher, the store). */
   public void reloadFromServer() {
      this.keepScroll();
      this.load();
   }

   private void load() {
      if (busy) {
         return;
      }
      busy = true;
      ServiceClient.request("cosmetics_get", null).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
         busy = false;
         if (error != null) {
            loadError = ServiceClient.errorMessage(error);
            data = null;
         } else {
            loadError = null;
            data = result;
         }
         this.keepScroll();
         this.init();
      }));
   }

   private void equip(String slot, String id) {
      if (busy) {
         return;
      }
      busy = true;
      ServiceClient.request("cosmetics_equip", Map.of("slot", slot, "id", id)).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
         busy = false;
         if (error != null) {
            Toasts.error("Couldn't change that", ServiceClient.errorMessage(error));
         } else {
            String name = this.nameOf(id.isEmpty() ? null : id);
            if (id.isEmpty()) {
               Toasts.info("Taken off", "");
            } else {
               Toasts.success(name == null ? "Equipped" : name + " equipped", "");
            }
            VexPlayer me = VexPlayer.get();
            if (me != null) {
               VexPlayer.set(me.withSlot(slot, look(id)));
            }
            announce();
            // Show it on straight away, then fetch the locker again; the grid stays where it was scrolled.
            this.keepScroll();
            this.init();
            this.load();
            return;
         }
         this.keepScroll();
         this.init();
      }));
   }

   /** Picks a colour: tried on straight away; saved (and shown to everyone if worn) when it's yours. */
   private void pickColour(JsonNode item, int rgb) {
      String id = item.path("id").asText();
      pickedColours.put(id, rgb);
      if (!item.path("unlocked").asBoolean() || busy) {
         return;
      }
      busy = true;
      ServiceClient.request("cosmetics_color", Map.of("id", id, "color", String.format("%06x", rgb))).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
         busy = false;
         if (error != null) {
            Toasts.error("Couldn't save that colour", ServiceClient.errorMessage(error));
            return;
         }
         if (isEquipped(item)) {
            VexPlayer me = VexPlayer.get();
            if (me != null) {
               VexPlayer.set(me.withSlot(kindOf(item), look(id)));
            }
            announce();
         }
      }));
   }

   /** Spends coins on an item (the button asks twice first). */
   private void buy(String id) {
      if (busy) {
         return;
      }
      busy = true;
      armed = "";
      ServiceClient.request("cosmetics_buy", Map.of("id", id)).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
         busy = false;
         if (error != null) {
            Toasts.error("Couldn't buy that", ServiceClient.errorMessage(error));
         } else {
            String name = this.nameOf(id);
            Toasts.success(name == null ? "It's yours!" : name + " is yours!", "Press Equip to wear it.");
            selected = id;
            this.load();
            return;
         }
         this.keepScroll();
         this.init();
      }));
   }

   /** Tells players nearby, so they see the change now instead of at their next check. */
   public static void announce() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }
      List<String> targets = new ArrayList<>();
      for (var player : mc.level.players()) {
         UUID id = player.getUUID();
         if (!id.equals(ServiceClient.uuid) && targets.size() < 200) {
            targets.add(id.toString());
         }
      }
      if (!targets.isEmpty()) {
         ServiceClient.request("send_player", Map.of("targets", targets));
      }
   }

   private void openStore() {
      if (busy) {
         return;
      }
      if (!ServiceClient.isConnected()) {
         Toasts.error("Not connected", "VexClient can't reach its server right now; try again in a moment.");
         return;
      }
      busy = true;
      ServiceClient.request("store_link", null).whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
         busy = false;
         if (error != null) {
            Toasts.error("Couldn't open the store", ServiceClient.errorMessage(error));
         } else {
            Browser.open(result.path("url").asText());
            Toasts.info("Store opened", "It's in your browser, signed in as you.");
         }
         this.keepScroll();
         this.init();
      }));
   }

   private static boolean isArmed(String id) {
      return armed.equals(id) && System.currentTimeMillis() - armedAt < 4000L;
   }

   private static String blankToNull(String id) {
      return id == null || id.isEmpty() ? null : id;
   }

   // ---------- Drawing helpers ----------

   private static IdentifierRef capeTexture(String id) {
      return IdentifierRef.ofVex("textures/" + org.vexclient.impl.cosmetics.VexCapes.texture(id) + ".png");
   }

   /** The cape's outer face (the 10x16 back panel at 1,1 of its 64x32 layout, scaled to 256x128). */
   private static void drawCapeFace(RenderScope scope, String id, int x, int y, int height) {
      int width = height * 10 / 16;
      scope.drawTexture(capeTexture(id), x, y, 4.0F, 4.0F, width, height, 40, 64, 256, 128);
   }

   private static void drawCentered(RenderScope scope, float scale, String text, int width, int y, int font, int color) {
      scope.drawText(scale, text, (width - (int)(Fonts.getWidth(text, font) * scale)) / 2, y, font, color);
   }

   private static void drawPill(RenderScope scope, int x, int y, String text, int background, int foreground) {
      float s = 0.5F;
      int w = (int)(Fonts.getWidth(text, Theme.FONT.value) * s) + 16;
      int h = 20;
      scope.drawRoundedRectangle(x, y, w, h, h / 2, background);
      scope.drawText(s, text, x + 7, y + (h - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, foreground);
   }

   /** A coin price in a pill: the coin and the amount. */
   private static void drawCoinPill(RenderScope scope, int x, int y, long price) {
      float s = 0.5F;
      String text = String.format("%,d", price);
      int w = (int)(Fonts.getWidth(text, Theme.FONT.value) * s) + 30;
      int h = 20;
      scope.drawRoundedRectangle(x, y, w, h, h / 2, 0x33FFC531);
      scope.drawTexture(Textures.COIN_IMAGE, x + 5, y + 3, 0.0F, 0.0F, 14, 14, 1, 1, 1, 1);
      scope.drawText(s, text, x + 23, y + (h - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, GOLD);
   }

   // ---------- Elements ----------

   /** A category in the left column. */
   private class CategoryRow extends Element {
      static final int HEIGHT = 34;
      private final String name;

      CategoryRow(String name, int height) {
         this.name = name;
         this.width = NAV_WIDTH;
         this.height = height;
      }

      public void render(RenderScope scope, ElementContext ctx) {
         boolean active = category.equals(this.name);
         int radius = Math.max(2, Theme.WIDGET_RADIUS.value - 2);
         if (active) {
            scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, Theme.withAlpha(0.14F, Theme.ACCENT.value));
            scope.drawRoundedRectangle(0, 9, 3, this.height - 18, 1, Theme.ACCENT.value);
         } else if (ctx.isHovering()) {
            scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, Theme.withAlpha(0.05F, Theme.FOREGROUND.value));
         }
         float s = 0.6F;
         int textY = (this.height - (int)(Fonts.getHeight() * s)) / 2;
         scope.drawText(s, this.name, 14, textY, Theme.FONT.value, active ? Theme.FOREGROUND.value : Theme.getMutedFg());
         String count = data == null ? "" : String.valueOf(allItems().stream().filter(inCategory(this.name)).count());
         scope.drawText(0.52F, count, this.width - 12 - (int)(Fonts.getWidth(count, Theme.getBodyFont()) * 0.52F), (this.height - (int)(Fonts.getHeight() * 0.52F)) / 2, Theme.getBodyFont(), Theme.getMutedFg());
      }

      public void click(int mouseX, int mouseY) {
         if (!category.equals(this.name)) {
            playClickSound();
            category = this.name;
            CosmeticsScreen.this.fillGrid();
         }
      }
   }

   /** Your coin balance. */
   private static class CoinsPill extends Element {
      static final int HEIGHT = 34;

      public void render(RenderScope scope, ElementContext ctx) {
         scope.drawRoundedRectangle(0, 0, this.width, this.height, Math.max(2, Theme.WIDGET_RADIUS.value - 2), 0x1FFFC531);
         scope.drawTexture(Textures.COIN_IMAGE, 10, (this.height - 18) / 2, 0.0F, 0.0F, 18, 18, 1, 1, 1, 1);
         String coins = data == null ? "–" : String.format("%,d", data.path("coins").asLong());
         float s = 0.62F;
         scope.drawText(s, coins, 36, (this.height - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, GOLD);
         float ls = 0.5F;
         scope.drawText(ls, "coins", this.width - 12 - (int)(Fonts.getWidth("coins", Theme.getBodyFont()) * ls), (this.height - (int)(Fonts.getHeight() * ls)) / 2, Theme.getBodyFont(), Theme.withAlpha(0.7F, GOLD));
      }
   }

   /** Opens the store, already signed in. */
   private class ShopButton extends Element {
      static final int HEIGHT = 38;

      public void render(RenderScope scope, ElementContext ctx) {
         int radius = Math.max(2, Theme.WIDGET_RADIUS.value - 2);
         scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, Theme.withAlpha(ctx.isHovering() ? 0.9F : 1.0F, Theme.ACCENT.value));
         float s = 0.6F;
         String label = "Shop cosmetics";
         int textWidth = (int)(Fonts.getWidth(label, Theme.FONT.value) * s);
         int start = (this.width - textWidth - 22) / 2;
         scope.drawTexture(Textures.ICON_COIN, start, (this.height - 15) / 2, 0.0F, 0.0F, 15, 15, Theme.ACCENT_FG.value);
         scope.drawText(s, label, start + 22, (this.height - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, Theme.ACCENT_FG.value);
      }

      public void click(int mouseX, int mouseY) {
         playClickSound();
         CosmeticsScreen.this.openStore();
      }
   }

   /** Cycles the grid's order. */
   private class SortButton extends Element {
      SortButton() {
         this.width = 132;
         this.height = TOP_BAR;
      }

      public void render(RenderScope scope, ElementContext ctx) {
         int radius = Math.max(2, Theme.WIDGET_RADIUS.value - 2);
         scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, 1, Theme.withAlpha(ctx.isHovering() ? 0.08F : 0.04F, Theme.FOREGROUND.value), Theme.withAlpha(0.1F, Theme.FOREGROUND.value));
         scope.drawTexture(Textures.ICON_SLIDERS, 12, (this.height - 14) / 2, 0.0F, 0.0F, 14, 14, Theme.getMutedFg());
         float s = 0.56F;
         scope.drawText(s, SORTS[sort], 34, (this.height - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, Theme.FOREGROUND.value);
      }

      public void click(int mouseX, int mouseY) {
         playClickSound();
         sort = (sort + 1) % SORTS.length;
         CosmeticsScreen.this.fillGrid();
      }
   }

   /** One cosmetic in the grid: its picture, name and whether it's yours or on. */
   private class ItemCard extends Element {
      private final String id;
      private final String name;
      private final boolean unlocked;
      private final boolean vexPlus;
      private final boolean free;
      private final long price;
      private final String kind;
      private final JsonNode item;

      ItemCard(JsonNode item, int width, int height) {
         this.item = item;
         this.id = item.path("id").asText();
         this.name = item.path("name").asText();
         this.unlocked = item.path("unlocked").asBoolean();
         this.vexPlus = item.path("vexPlus").asBoolean();
         this.free = item.path("free").asBoolean();
         this.price = item.path("priceCoins").asLong(0L);
         this.kind = kindOf(item);
         this.width = width;
         this.height = height;
      }

      public void render(RenderScope scope, ElementContext ctx) {
         JsonNode current = selectedItem();
         boolean isSelected = current != null && current.path("id").asText().equals(this.id);
         boolean isEquipped = CosmeticsScreen.isEquipped(this.item);
         int radius = Theme.WIDGET_RADIUS.value;
         int art = this.height - 26;
         int border = isSelected ? Theme.ACCENT.value : Theme.withAlpha(ctx.isHovering() ? 0.2F : 0.07F, Theme.FOREGROUND.value);
         scope.drawRoundedRectangle(0, 0, this.width, art, radius, isSelected ? 2 : 1, Theme.withAlpha(ctx.isHovering() || isSelected ? 0.07F : 0.04F, Theme.FOREGROUND.value), border);
         // A soft glow behind the picture.
         int glow = Math.min(this.width, art) * 3 / 5;
         scope.drawRoundedRectangle((this.width - glow) / 2, (art - glow) / 2, glow, glow, glow / 2, Theme.withAlpha(0.06F, this.vexPlus ? GOLD : Theme.ACCENT.value));

         if (this.kind.equals("cape")) {
            int faceHeight = art * 7 / 10;
            int faceWidth = faceHeight * 10 / 16;
            int fx = (this.width - faceWidth) / 2;
            int fy = (art - faceHeight) / 2;
            scope.drawRoundedRectangle(fx - 1, fy - 1, faceWidth + 2, faceHeight + 2, 2, 0x55000000);
            drawCapeFace(scope, this.id, fx, fy, faceHeight);
            if (!this.unlocked) {
               scope.drawRoundedRectangle(fx, fy, faceWidth, faceHeight, 2, 0x88000000);
            }
         } else {
            // The item itself, turning slowly; wings are shown from behind.
            float age = (System.currentTimeMillis() % 1_000_000L) / 50.0F;
            float turn = (float)Math.sin(age / 40.0F) * 25.0F;
            float itemYaw = (this.kind.equals("wings") ? 180.0F : 25.0F) + turn;
            int pad = art / 8;
            PlayerPreview.renderItem(scope, look(this.id), pad, pad + 4, this.width - pad * 2, art - pad * 2, itemYaw, 15.0F, age);
         }
         // Items you can colour have a palette button in the corner, which opens the colour picker.
         if (colourable(this.item)) {
            int size = PALETTE;
            int px = this.width - size - 8, py = art - size - 8;
            boolean open = pickerFor.equals(this.id);
            boolean over = ctx.isHovering(px, py, size, size);
            scope.drawRoundedRectangle(px, py, size, size, size / 2, open ? Theme.ACCENT.value : over ? 0xAA000000 : 0x77000000);
            int rgb = colourOf(this.item);
            int dot = 6;
            scope.drawRoundedRectangle(px + size - dot - 2, py + size - dot - 2, dot, dot, dot / 2, 0xFF000000 | (rgb >= 0 ? rgb : 0xFFFFFF));
            scope.drawTexture(Textures.ICON_PALETTE, px + 5, py + 5, 0.0F, 0.0F, size - 10, size - 10, open ? Theme.ACCENT_FG.value : 0xFFE8EEF5);
         }

         if (this.vexPlus) {
            drawPill(scope, 8, 8, "VEX+", 0x33FFC531, GOLD);
         } else if (this.free) {
            drawPill(scope, 8, 8, "FREE", 0x336EE7A0, 0xFF6EE7A0);
         } else if (!this.unlocked && this.price > 0) {
            drawCoinPill(scope, 8, 8, this.price);
         }
         if (isEquipped) {
            int dot = 18;
            scope.drawRoundedRectangle(this.width - dot - 8, 8, dot, dot, dot / 2, Theme.ACCENT.value);
            scope.drawTexture(Textures.ICON_CHECK, this.width - dot - 8 + 4, 12, 0.0F, 0.0F, 10, 10, Theme.ACCENT_FG.value);
         } else if (!this.unlocked) {
            int dot = 18;
            scope.drawRoundedRectangle(this.width - dot - 8, 8, dot, dot, dot / 2, 0x66000000);
            scope.drawTexture(Textures.ICON_LOCK, this.width - dot - 8 + 4, 12, 0.0F, 0.0F, 10, 10, 0xFFE8EEF5);
         }

         String title = Fonts.ellipsize(this.name, Theme.FONT.value, 0.56F, this.width - 8);
         drawCentered(scope, 0.56F, title, this.width, art + 8, Theme.FONT.value, isSelected ? Theme.FOREGROUND.value : Theme.PRIMARY_FG.value);
      }

      public void click(int mouseX, int mouseY) {
         playClickSound();
         int art = this.height - 26;
         if (colourable(this.item) && mouseX >= this.width - PALETTE - 8 && mouseX <= this.width - 8 && mouseY >= art - PALETTE - 8 && mouseY <= art - 8) {
            pickerFor = pickerFor.equals(this.id) ? "" : this.id;
            selected = this.id;
            return;
         }
         if (!selected.equals(this.id)) {
            pickerFor = "";
         }
         selected = this.id;
         yaw = facingFor(this.item);
      }
   }

   /** Which way the preview turns when an item is picked: headwear and pets from the front, wings and capes from the back. */
   private static float facingFor(JsonNode item) {
      String kind = kindOf(item);
      return kind.equals("hat") || kind.equals("pet") ? 20.0F : 160.0F;
   }

   /** The palette button on a card's picture. */
   private static final int PALETTE = 24;

   /** A half-width button for one shoulder: filled to put the pet there, outlined to take it off. */
   private static void drawShoulderButton(RenderScope scope, ElementContext ctx, int x, int y, int width, String on, String off, boolean there) {
      int height = Preview.BUTTON_HEIGHT;
      boolean hovered = ctx.isHovering(x, y, width, height);
      int r = Math.max(2, Theme.WIDGET_RADIUS.value - 2);
      String label = there ? off : on;
      int color;
      if (there) {
         color = Theme.FOREGROUND.value;
         scope.drawRoundedRectangle(x, y, width, height, r, 1, Theme.withAlpha(hovered ? 0.08F : 0.03F, Theme.FOREGROUND.value), Theme.withAlpha(0.18F, Theme.FOREGROUND.value));
      } else {
         color = Theme.ACCENT_FG.value;
         scope.drawRoundedRectangle(x, y, width, height, r, Theme.withAlpha(hovered ? 0.88F : 1.0F, Theme.ACCENT.value));
      }
      float s = Math.min(0.56F, (width - 12) / (float)Math.max(1, Fonts.getWidth(label, Theme.FONT.value)));
      scope.drawText(s, label, x + (width - (int)(Fonts.getWidth(label, Theme.FONT.value) * s)) / 2, y + (height - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, color);
   }

   /** The big preview on the right: your character wearing the selected item, and its button. */
   private class Preview extends Element {
      private static final int BUTTON_HEIGHT = 40;
      private boolean dragging;

      private int buttonY() {
         return this.height - BUTTON_HEIGHT - 12;
      }

      public void render(RenderScope scope, ElementContext ctx) {
         int radius = Theme.WIDGET_RADIUS.value;
         scope.drawRoundedRectangle(0, 0, this.width, this.height, radius, 1, Theme.withAlpha(0.04F, Theme.FOREGROUND.value), Theme.withAlpha(0.07F, Theme.FOREGROUND.value));
         JsonNode item = selectedItem();
         String id = item == null ? "" : item.path("id").asText();
         boolean unlocked = item != null && item.path("unlocked").asBoolean();
         boolean isEquipped = CosmeticsScreen.isEquipped(item);
         String kind = kindOf(item);

         // Floor shadow and the character.
         int infoHeight = 54;
         int stageBottom = this.buttonY() - infoHeight;
         int stageTop = 16;
         int shadowWidth = this.width * 2 / 5;
         scope.drawRoundedRectangle((this.width - shadowWidth) / 2, stageBottom - 14, shadowWidth, 10, 5, 0x40000000);
         // The character stands still; drag to turn it.
         float age = (System.currentTimeMillis() % 1_000_000L) / 50.0F;
         // Your outfit, with the selected item in its slot.
         String cape = kind.equals("cape") ? id : equipped("cape");
         String hat = look(kind.equals("hat") ? id : equipped("hat"));
         // Capes are hidden under wings, so wings come off while a cape is being tried on.
         String wings = kind.equals("cape") ? "" : look(kind.equals("wings") ? id : equipped("wings"));
         String pet = look(equipped("pet"));
         String pet2 = look(equipped("pet2"));
         if (kind.equals("pet") && petSlotOf(id).isEmpty()) {
            // Trying a pet on: it sits on a free shoulder (the left one if both are taken).
            if (!pet.isEmpty() && pet2.isEmpty()) {
               pet2 = look(id);
            } else {
               pet = look(id);
            }
         }
         // The character sits below the hint, with room above it for a tall hat or a flying pet.
         int figureTop = stageTop + 14;
         PlayerPreview.render(scope, cape, blankToNull(hat), blankToNull(wings), blankToNull(pet), blankToNull(pet2), 0, figureTop, this.width, stageBottom - figureTop - 8, yaw, 8.0F, age);
         if (item == null) {
            drawCentered(scope, 0.56F, data == null ? "Loading..." : "Pick something to preview", this.width, stageBottom / 2, Theme.getBodyFont(), Theme.getMutedFg());
         }
         drawCentered(scope, 0.46F, "DRAG TO TURN", this.width, stageTop, Theme.FONT.value, Theme.withAlpha(0.35F, Theme.FOREGROUND.value));

         // What it is.
         if (item != null) {
            drawCentered(scope, 0.48F, isEquipped ? "Equipped" : "Previewing", this.width, stageBottom + 4, Theme.getBodyFont(), isEquipped ? Theme.ACCENT.value : Theme.getMutedFg());
            String name = Fonts.ellipsize(item.path("name").asText(), Theme.FONT.value, 0.7F, this.width - 20);
            drawCentered(scope, 0.7F, name, this.width, stageBottom + 18, Theme.FONT.value, Theme.FOREGROUND.value);
            String description = Fonts.ellipsize(item.path("description").asText(), Theme.getBodyFont(), 0.48F, this.width - 20);
            drawCentered(scope, 0.48F, description, this.width, stageBottom + 38, Theme.getBodyFont(), Theme.getMutedFg());
         }

         // The colour picker, over the bottom of the stage, while its palette button is on.
         if (item != null && colourable(item) && pickerFor.equals(id)) {
            this.drawPicker(scope, ctx, item, stageBottom);
         }

         // The buttons: a pet you own gets one per shoulder.
         if (item != null && kind.equals("pet") && unlocked) {
            int by = this.buttonY();
            int half = (this.width - 24 - 8) / 2;
            drawShoulderButton(scope, ctx, 12, by, half, "Left shoulder", "Off left shoulder", id.equals(equipped("pet")));
            drawShoulderButton(scope, ctx, 12 + half + 8, by, half, "Right shoulder", "Off right shoulder", id.equals(equipped("pet2")));
         } else if (item != null) {
            int by = this.buttonY();
            int bx = 12;
            int bw = this.width - 24;
            boolean hovered = ctx.isHovering(bx, by, bw, BUTTON_HEIGHT);
            int r = Math.max(2, radius - 2);
            String label;
            int textColor;
            if (isEquipped) {
               label = "Unequip";
               textColor = Theme.FOREGROUND.value;
               scope.drawRoundedRectangle(bx, by, bw, BUTTON_HEIGHT, r, 1, Theme.withAlpha(hovered ? 0.08F : 0.03F, Theme.FOREGROUND.value), Theme.withAlpha(0.18F, Theme.FOREGROUND.value));
            } else if (unlocked) {
               label = "Equip";
               textColor = Theme.ACCENT_FG.value;
               scope.drawRoundedRectangle(bx, by, bw, BUTTON_HEIGHT, r, Theme.withAlpha(hovered ? 0.88F : 1.0F, Theme.ACCENT.value));
            } else {
               long price = item.path("priceCoins").asLong(0L);
               if (item.path("vexPlus").asBoolean()) {
                  label = "Get Vex+ to unlock";
               } else if (price <= 0) {
                  label = "Get it in the store";
               } else if (coins() < price) {
                  label = String.format("Get coins (%,d needed)", price);
               } else if (isArmed(id)) {
                  label = String.format("Click again to buy (%,d)", price);
               } else {
                  label = String.format("Buy for %,d coins", price);
               }
               textColor = 0xFF1A1305;
               scope.drawRoundedRectangle(bx, by, bw, BUTTON_HEIGHT, r, Theme.withAlpha(hovered ? 0.88F : 1.0F, GOLD));
            }
            float s = 0.62F;
            scope.drawText(s, label, bx + (bw - (int)(Fonts.getWidth(label, Theme.FONT.value) * s)) / 2, by + (BUTTON_HEIGHT - (int)(Fonts.getHeight() * s)) / 2, Theme.FONT.value, textColor);
         }
      }

      // The picker: two rows of swatches in a box above the item's name.
      private static final int COLUMNS = 8;
      private static final int SWATCH_GAP = 6;

      private int swatch() {
         return Math.max(12, Math.min(24, (this.width - 40 - SWATCH_GAP * (COLUMNS - 1)) / COLUMNS));
      }

      private int pickerHeight() {
         return 30 + this.swatch() * 2 + SWATCH_GAP;
      }

      private int pickerY(int stageBottom) {
         return stageBottom - this.pickerHeight() - 10;
      }

      private int stageBottom() {
         return this.buttonY() - 54;
      }

      private void drawPicker(RenderScope scope, ElementContext ctx, JsonNode item, int stageBottom) {
         int size = this.swatch();
         int boxW = size * COLUMNS + SWATCH_GAP * (COLUMNS - 1) + 20;
         int bx = (this.width - boxW) / 2, by = this.pickerY(stageBottom);
         scope.drawRoundedRectangle(bx, by, boxW, this.pickerHeight(), Math.max(2, Theme.WIDGET_RADIUS.value - 2), 1, 0xE0101418, Theme.withAlpha(0.12F, Theme.FOREGROUND.value));
         String title = item.path("unlocked").asBoolean() ? "Colour" : "Colour (try it on)";
         scope.drawText(0.48F, title, bx + 10, by + 8, Theme.FONT.value, Theme.getMutedFg());
         int current = colourOf(item);
         for (int i = 0; i < SWATCHES.length; ++i) {
            int sx = bx + 10 + i % COLUMNS * (size + SWATCH_GAP), sy = by + 24 + i / COLUMNS * (size + SWATCH_GAP);
            boolean on = SWATCHES[i] == current;
            boolean over = ctx.isHovering(sx, sy, size, size);
            if (on || over) {
               scope.drawRoundedRectangle(sx - 2, sy - 2, size + 4, size + 4, (size + 4) / 2, on ? Theme.ACCENT.value : Theme.withAlpha(0.5F, Theme.FOREGROUND.value));
            }
            scope.drawRoundedRectangle(sx, sy, size, size, size / 2, 1, 0xFF000000 | SWATCHES[i], 0x40FFFFFF);
         }
      }

      /** The swatch under a point in the open picker, or -1. */
      private int swatchAt(int mouseX, int mouseY) {
         JsonNode item = selectedItem();
         if (item == null || !colourable(item) || !pickerFor.equals(item.path("id").asText())) {
            return -1;
         }
         int size = this.swatch();
         int boxW = size * COLUMNS + SWATCH_GAP * (COLUMNS - 1) + 20;
         int bx = (this.width - boxW) / 2, by = this.pickerY(this.stageBottom());
         for (int i = 0; i < SWATCHES.length; ++i) {
            int sx = bx + 10 + i % COLUMNS * (size + SWATCH_GAP), sy = by + 24 + i / COLUMNS * (size + SWATCH_GAP);
            if (mouseX >= sx - 2 && mouseX <= sx + size + 2 && mouseY >= sy - 2 && mouseY <= sy + size + 2) {
               return i;
            }
         }
         return -1;
      }

      private boolean inPicker(double mouseX, double mouseY) {
         JsonNode item = selectedItem();
         if (item == null || !colourable(item) || !pickerFor.equals(item.path("id").asText())) {
            return false;
         }
         int by = this.pickerY(this.stageBottom());
         return mouseY >= by && mouseY <= by + this.pickerHeight();
      }

      public void mouseClicked(double mouseX, double mouseY, int button) {
         this.dragging = button == 0 && mouseX >= 0 && mouseX <= this.width && mouseY >= 0 && mouseY < this.buttonY() && !this.inPicker(mouseX, mouseY);
      }

      public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
         if (this.dragging) {
            yaw -= (float)deltaX * 1.2F;
         }
      }

      public void mouseReleased(double mouseX, double mouseY, int button) {
         this.dragging = false;
      }

      public void click(int mouseX, int mouseY) {
         int pick = this.swatchAt(mouseX, mouseY);
         if (pick >= 0) {
            playClickSound();
            CosmeticsScreen.this.pickColour(selectedItem(), SWATCHES[pick]);
            return;
         }
         int by = this.buttonY();
         if (mouseY < by || mouseY > by + BUTTON_HEIGHT || mouseX < 12 || mouseX > this.width - 12) {
            return;
         }
         JsonNode item = selectedItem();
         if (item == null) {
            return;
         }
         playClickSound();
         String id = item.path("id").asText();
         String slot = kindOf(item);
         long price = item.path("priceCoins").asLong(0L);
         if (slot.equals("pet") && item.path("unlocked").asBoolean()) {
            // One button per shoulder: put it on that shoulder, or take it off if it's there.
            String shoulder = mouseX < this.width / 2 ? "pet" : "pet2";
            CosmeticsScreen.this.equip(shoulder, id.equals(equipped(shoulder)) ? "" : id);
         } else if (CosmeticsScreen.isEquipped(item)) {
            CosmeticsScreen.this.equip(slot, "");
         } else if (item.path("unlocked").asBoolean()) {
            CosmeticsScreen.this.equip(slot, id);
         } else if (!item.path("vexPlus").asBoolean() && price > 0 && coins() >= price) {
            if (isArmed(id)) {
               CosmeticsScreen.this.buy(id);
            } else {
               armed = id;
               armedAt = System.currentTimeMillis();
            }
         } else {
            CosmeticsScreen.this.openStore();
         }
      }
   }
}
