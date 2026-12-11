package org.vexclient.ui.screens;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.vexclient.config.Theme;
import org.vexclient.mod.mods.WaypointsMod;
import org.vexclient.mod.mods.WaypointsMod.Waypoint;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.components.inputs.TextInput;
import org.vexclient.ui.elements.ActionButton;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.resources.Textures;

/** The waypoints in this world/server and dimension: rename them (just type in the name), or delete them. */
public class WaypointsScreen extends PanelScreen {
   private static final int ROW_HEIGHT = 34;
   private static final int ROW_GAP = 8;
   private static final int GAP = 10;
   /** The waypoint whose name box starts focused (a new one, to name it right away). */
   private static Waypoint focusOn;

   public WaypointsScreen() {
      super("Waypoints", -1);
   }

   public static WaypointsScreen open(Waypoint rename) {
      focusOn = rename;
      return new WaypointsScreen();
   }

   protected void panel() {
      int x = this.contentX;
      int width = this.contentWidth;
      this.draw((new Label(() -> "Waypoints", 1.15F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(x, this.contentY + 2));
      String place = WaypointsMod.placeName();
      this.draw((new Label(() -> place, 0.66F, Theme::getBodyFont, Theme::getMutedFg)).position(x, this.contentY + 28));
      ActionButton add = new ActionButton(Textures.ICON_CHECK, "Add waypoint here", false, () -> {
         Waypoint w = WaypointsMod.add("Waypoint " + (WaypointsMod.here().size() + 1));
         focusOn = w;
         this.init();
      });
      this.draw(add.position(x + width - add.width, this.contentY + 4));

      int y = this.contentY + 58;
      Scroll list = (new Scroll(0)).noBackground();
      this.draw(list.dimensions(scrollWidth(width), this.contentY + this.contentHeight - y).position(x, y));
      List<Waypoint> here = new ArrayList<>(WaypointsMod.here());
      if (here.isEmpty()) {
         String text = Minecraft.getInstance().level == null ? "Join a world to see its waypoints." : "No waypoints here yet. Add one above, or with the Add waypoint key.";
         list.draw((new Label(() -> text, 0.64F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
         focusOn = null;
         return;
      }
      int rowWidth = scrollContentWidth(width);
      int rowY = 0;
      for (int i = 0; i < here.size(); ++i) {
         Waypoint w = here.get(i);
         String fallback = "Waypoint " + (i + 1);
         ActionButton delete = new ActionButton(Textures.ICON_TRASH, "Delete", true, () -> {
            WaypointsMod.remove(w);
            this.init();
         });
         int nameWidth = Math.min(280, rowWidth / 2);
         boolean naming = w == focusOn;
         // A new waypoint starts with an empty box (its default name as the hint), ready to type over.
         TextInput name = new TextInput(naming ? w.name : fallback, 40, nameWidth, (t) -> {
            w.name = t.isBlank() ? (naming ? w.name : fallback) : t.trim();
            WaypointsMod.save();
         }).text(naming ? "" : w.name).onEnter(() -> {
            this.init();
         });
         if (naming) {
            name.focused = true;
            name.cursorPosition = 0;
         }
         list.draw(name.position(0, rowY));
         String where = w.x + ", " + w.y + ", " + w.z + distance(w);
         list.draw((new Label(() -> where, 0.62F, Theme::getBodyFont, Theme::getMutedFg)).position(nameWidth + GAP, rowY + 12));
         list.draw(delete.position(rowWidth - delete.width, rowY + (ROW_HEIGHT - delete.height) / 2));
         rowY += ROW_HEIGHT + ROW_GAP;
      }
      focusOn = null;
   }

   private static String distance(Waypoint w) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return "";
      }
      long m = Math.round(Math.sqrt(mc.player.distanceToSqr(w.x + 0.5, w.y, w.z + 0.5)));
      return "  ·  " + m + "m away";
   }
}
