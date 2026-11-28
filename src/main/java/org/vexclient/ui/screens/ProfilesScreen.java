package org.vexclient.ui.screens;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import org.vexclient.client.ServiceClient;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.ConfigManager;
import org.vexclient.config.Theme;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.components.ProfileRow;
import org.vexclient.ui.components.SectionNav;
import org.vexclient.ui.components.inputs.TextInput;
import org.vexclient.ui.elements.ActionButton;
import org.vexclient.ui.elements.ChipGroup;
import org.vexclient.ui.elements.Divider;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.elements.SwitchButton;
import org.vexclient.ui.resources.Textures;

/**
 * Profiles: save your settings to your account, share them with an ID, load other people's by ID,
 * and browse public ones. Profiles live on the VexClient server; loading one backs up your current
 * settings first so it can be undone.
 */
public class ProfilesScreen extends PanelScreen {
   private static final int NAV_WIDTH = 170;
   private static final int NAV_GAP = 16;
   private static final int ROW_GAP = 8;
   private static final int FIELD_GAP = 8;
   private static final String POPULAR = "Most loaded";
   private static final String NEWEST = "Newest";
   // Kept while the menu is open, so switching sections or re-laying out keeps what was typed.
   private static Section section = Section.MINE;
   private static String nameText = "";
   private static boolean makePublic = true;
   private static String idText = "";
   private static String searchText = "";
   private static String sort = POPULAR;
   private static List<JsonNode> mine = null;
   private static List<JsonNode> discovered = null;
   private static boolean moreToDiscover = false;
   private static int discoverPage = 0;
   private static String status = "";
   private static boolean statusIsError = false;
   private static String confirmDelete = null;
   private static boolean busy = false;
   /** Why a list couldn't be loaded (e.g. not connected), shown in place of the list. */
   private static String listError = null;

   public ProfilesScreen() {
      super("Profiles", org.vexclient.ui.components.Sidebar.PROFILES);
   }

   protected void panel() {
      List<SectionNav.Item> items = Stream.of(Section.values()).map((s) -> new SectionNav.Item(s.icon, s.title)).toList();
      this.draw((new SectionNav("PROFILES", items, section.ordinal(), NAV_WIDTH, (i) -> {
         section = Section.values()[i];
         status = "";
         listError = null;
         confirmDelete = null;
         this.init();
         this.loadSection();
      })).position(this.contentX, this.contentY + 4));
      int dividerX = this.contentX + NAV_WIDTH + NAV_GAP;
      this.draw((new Divider(1)).dimensions(1, this.panelHeight).position(dividerX, this.panelY));
      int x = dividerX + 1 + NAV_GAP + 4;
      int width = this.contentX + this.contentWidth - x;
      this.draw((new Label(() -> section.title, 1.15F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(x, this.contentY + 2));
      this.draw((new Label(() -> section.description, 0.66F, Theme::getBodyFont, Theme::getMutedFg)).position(x, this.contentY + 28));

      int y = this.contentY + 58;
      switch (section) {
         case MINE -> y = this.drawMine(x, y, width);
         case LOAD -> y = this.drawLoad(x, y, width);
         case DISCOVER -> y = this.drawDiscover(x, y, width);
      }

      // Status line at the bottom: what just happened, or why it didn't.
      this.draw((new Label(() -> busy ? "Working..." : status, 0.6F, Theme::getBodyFont, () -> statusIsError ? 0xFFFF6B6B : Theme.ACCENT.value)).position(x, this.contentY + this.contentHeight - 12));
      if (mine == null && section == Section.MINE || discovered == null && section == Section.DISCOVER) {
         this.loadSection();
      }
   }

   // ---------- My profiles ----------

   private int drawMine(int x, int y, int width) {
      SwitchButton visibility = new SwitchButton("Public", "Private", () -> makePublic, () -> makePublic = !makePublic);
      ActionButton save = new ActionButton(Textures.ICON_CHECK, "Save current settings", false, this::saveNew);
      int nameWidth = width - visibility.width - save.width - FIELD_GAP * 2;
      TextInput name = new TextInput("Profile name", 32, nameWidth, (t) -> nameText = t).text(nameText).onEnter(this::saveNew);
      this.draw(name.position(x, y));
      this.draw(visibility.position(x + nameWidth + FIELD_GAP, y));
      this.draw(save.position(x + width - save.width, y));
      y += 34 + 14;

      Scroll list = this.list(x, y, width);
      if (listError != null) {
         this.message(list, listError);
      } else if (mine == null) {
         this.message(list, "Loading your profiles...");
      } else if (mine.isEmpty()) {
         this.message(list, "No profiles yet. Name one above and save your current settings.");
      } else {
         int rowY = 0;
         for (JsonNode p : mine) {
            String id = p.path("id").asText();
            boolean isPublic = p.path("public").asBoolean();
            String details = "ID " + id + "  ·  " + (isPublic ? "Public" : "Private") + "  ·  " + loads(p);
            List<ProfileRow.Action> actions = new ArrayList<>();
            actions.add(ProfileRow.Action.primary("Load", () -> this.load(id)));
            actions.add(ProfileRow.Action.normal("Update", () -> this.update(p)));
            actions.add(ProfileRow.Action.normal(isPublic ? "Make private" : "Make public", () -> this.setPublic(id, !isPublic)));
            actions.add(ProfileRow.Action.normal("Copy ID", () -> this.copyId(id)));
            actions.add(id.equals(confirmDelete) ? ProfileRow.Action.danger("Confirm delete", () -> this.delete(id)) : ProfileRow.Action.danger("Delete", () -> {
               confirmDelete = id;
               this.init();
            }));
            list.draw((new ProfileRow(p.path("name").asText(), details, actions, scrollContentWidth(width))).position(0, rowY));
            rowY += ProfileRow.HEIGHT + ROW_GAP;
         }
      }
      return y;
   }

   private void saveNew() {
      if (nameText.isBlank()) {
         this.setStatus("Give the profile a name first", true);
         return;
      }
      Map<String, Object> data = Map.of("name", nameText.trim(), "public", makePublic, "data", ConfigManager.snapshot());
      this.call("profile_save", data, (result) -> {
         nameText = "";
         mine = null;
         this.setStatus("Saved “" + result.path("name").asText() + "” · ID " + result.path("id").asText() + (result.path("public").asBoolean() ? " (public)" : " (private)"), false);
      });
   }

   private void update(JsonNode profile) {
      Map<String, Object> data = Map.of("id", profile.path("id").asText(), "name", profile.path("name").asText(), "public", profile.path("public").asBoolean(), "data", ConfigManager.snapshot());
      this.call("profile_save", data, (result) -> {
         mine = null;
         this.setStatus("Updated “" + result.path("name").asText() + "” with your current settings", false);
      });
   }

   private void setPublic(String id, boolean isPublic) {
      this.call("profile_set_public", Map.of("id", id, "public", isPublic), (result) -> {
         mine = null;
         this.setStatus(isPublic ? "Public: anyone can load it with ID " + id + " and find it in Discover" : "Private: only you can load it now", false);
      });
   }

   private void delete(String id) {
      confirmDelete = null;
      this.call("profile_delete", id, (result) -> {
         mine = null;
         this.setStatus("Deleted the profile", false);
      });
   }

   // ---------- Load by ID ----------

   private int drawLoad(int x, int y, int width) {
      ActionButton load = new ActionButton(Textures.ICON_CHECK, "Load profile", false, () -> this.load(idText));
      int fieldWidth = Math.min(260, width - load.width - FIELD_GAP);
      TextInput id = new TextInput("Profile ID, e.g. K7Q2MZ9X", 12, fieldWidth, (t) -> idText = t).text(idText).onEnter(() -> this.load(idText));
      this.draw(id.position(x, y));
      this.draw(load.position(x + fieldWidth + FIELD_GAP, y));
      y += 34 + 18;
      String note = "Loading replaces your VexClient settings (your key bindings stay). You can undo it.";
      this.draw((new Label(() -> note, 0.6F, Theme::getBodyFont, Theme::getMutedFg)).position(x, y));
      y += 26;
      if (ConfigManager.hasProfileBackup()) {
         this.draw((new ActionButton(Textures.ICON_RESET, "Undo last load", true, this::undo)).position(x, y));
      }
      return y;
   }

   private void load(String id) {
      if (id == null || id.isBlank()) {
         this.setStatus("Enter a profile ID first", true);
         return;
      }
      this.call("profile_get", id.trim(), (result) -> {
         ConfigManager.backupBeforeProfile();
         ConfigManager.apply(result.path("data"));
         this.setStatus("Loaded “" + result.path("name").asText() + "” by " + result.path("ownerName").asText("someone") + ". Undo is under Load by ID.", false);
      });
   }

   private void undo() {
      if (ConfigManager.undoProfile()) {
         this.setStatus("Your previous settings are back", false);
      } else {
         this.setStatus("There's nothing to undo", true);
      }
   }

   // ---------- Discover ----------

   private int drawDiscover(int x, int y, int width) {
      ChipGroup sorts = new ChipGroup(List.of(POPULAR, NEWEST), sort, (s) -> {
         sort = s;
         discovered = null;
         discoverPage = 0;
         this.loadSection();
      });
      ActionButton search = new ActionButton(Textures.ICON_SEARCH, "Search", false, this::search);
      int fieldWidth = width - search.width - sorts.width - FIELD_GAP * 2;
      TextInput query = new TextInput("Search by name or player", 32, fieldWidth, (t) -> searchText = t).text(searchText).onEnter(this::search);
      this.draw(query.position(x, y));
      this.draw(search.position(x + fieldWidth + FIELD_GAP, y));
      this.draw(sorts.position(x + width - sorts.width, y + 3));
      y += 34 + 14;

      Scroll list = this.list(x, y, width);
      if (listError != null) {
         this.message(list, listError);
      } else if (discovered == null) {
         this.message(list, "Loading public profiles...");
      } else if (discovered.isEmpty()) {
         this.message(list, searchText.isBlank() ? "No public profiles yet. Make one of yours public to share it here." : "No public profiles match “" + searchText + "”");
      } else {
         int rowY = 0;
         for (JsonNode p : discovered) {
            String id = p.path("id").asText();
            String details = "by " + p.path("ownerName").asText("someone") + "  ·  " + loads(p) + "  ·  ID " + id;
            List<ProfileRow.Action> actions = List.of(ProfileRow.Action.primary("Load", () -> this.load(id)), ProfileRow.Action.normal("Copy ID", () -> this.copyId(id)));
            list.draw((new ProfileRow(p.path("name").asText(), details, actions, scrollContentWidth(width))).position(0, rowY));
            rowY += ProfileRow.HEIGHT + ROW_GAP;
         }
         if (moreToDiscover) {
            list.draw((new ActionButton(Textures.ICON_CHEVRON_DOWN, "Show more", true, () -> {
               ++discoverPage;
               this.fetchDiscover(true);
            })).position(0, rowY));
         }
      }
      return y;
   }

   private void search() {
      discovered = null;
      discoverPage = 0;
      this.loadSection();
   }

   private void fetchDiscover(boolean append) {
      Map<String, Object> data = Map.of("query", searchText.trim(), "page", discoverPage, "sort", sort.equals(NEWEST) ? "new" : "popular");
      this.call("profile_discover", data, (result) -> {
         List<JsonNode> page = new ArrayList<>();
         result.path("profiles").forEach(page::add);
         if (append && discovered != null) {
            List<JsonNode> all = new ArrayList<>(discovered);
            all.addAll(page);
            discovered = all;
         } else {
            discovered = page;
         }
         moreToDiscover = result.path("more").asBoolean();
      });
   }

   // ---------- Shared ----------

   /** Fetches what the open section shows, if it isn't loaded yet. */
   private void loadSection() {
      if (listError != null) {
         return;
      }
      if (section == Section.MINE && mine == null) {
         this.call("profile_mine", null, (result) -> {
            List<JsonNode> list = new ArrayList<>();
            result.forEach(list::add);
            mine = list;
         });
      } else if (section == Section.DISCOVER && discovered == null) {
         this.fetchDiscover(false);
      }
   }

   /** Sends a request; on the game thread afterwards, runs onSuccess or shows the error, then redraws. */
   private void call(String method, Object data, Consumer<JsonNode> onSuccess) {
      if (busy) {
         return;
      }
      busy = true;
      CompletableFuture<JsonNode> request = ServiceClient.request(method, data);
      request.whenComplete((result, error) -> Minecraft.getInstance().execute(() -> {
         busy = false;
         if (error != null) {
            this.setStatus(ServiceClient.errorMessage(error), true);
            if (method.equals("profile_mine") || method.equals("profile_discover")) {
               // Don't keep asking: show why, until the section is opened again.
               listError = ServiceClient.errorMessage(error);
            }
         } else {
            listError = null;
            onSuccess.accept(result);
         }
         this.init();
         this.loadSection();
      }));
      this.init();
   }

   private void copyId(String id) {
      Minecraft.getInstance().keyboardHandler.setClipboard(id);
      this.setStatus("Copied ID " + id, false);
      this.init();
   }

   private void setStatus(String message, boolean error) {
      status = message;
      statusIsError = error;
   }

   private Scroll list(int x, int y, int width) {
      Scroll list = (new Scroll(0)).noBackground();
      this.draw(list.dimensions(scrollWidth(width), this.contentY + this.contentHeight - 22 - y).position(x, y));
      return list;
   }

   private void message(Scroll list, String text) {
      list.draw((new Label(() -> text, 0.64F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
   }

   private static String loads(JsonNode profile) {
      int n = profile.path("downloads").asInt();
      return n == 1 ? "1 load" : n + " loads";
   }

   /** Fresh lists next time the screen is opened from elsewhere. */
   public static ProfilesScreen open() {
      mine = null;
      discovered = null;
      discoverPage = 0;
      status = "";
      confirmDelete = null;
      listError = null;
      return new ProfilesScreen();
   }

   private static enum Section {
      MINE("My profiles", "Save your settings to your account and share them with an ID", Textures.ICON_PROFILES),
      LOAD("Load by ID", "Load a profile someone shared with you", Textures.ICON_DOWNLOAD),
      DISCOVER("Discover", "Browse profiles other players made public", Textures.ICON_DISCOVER);

      final String title;
      final String description;
      final IdentifierRef icon;

      Section(String title, String description, IdentifierRef icon) {
         this.title = title;
         this.description = description;
         this.icon = icon;
      }
   }
}
