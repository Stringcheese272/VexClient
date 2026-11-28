package org.vexclient.mod.mods;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.ui.RenderScopeImpl;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

/** Replaces the sidebar scoreboard with one you can move, resize and restyle. */
public class ScoreboardMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty hideNumbers = Property.bool(false);
   private static final BoolProperty showTitle = Property.bool(true);
   private static final BoolProperty textShadow = Property.bool(false);
   private static final ColorProperty titleColor = Property.color(0x66000000);
   private static final ModLayout layout = createLayout();
   private static final int MAX_LINES = 15;
   private static final int LINE = 18;
   private static final int PAD = 4;
   private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparing(PlayerScoreEntry::value).reversed()
      .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

   public ScoreboardMod() {
      super((new ModSpec("Scoreboard", "scoreboard")).description("Move, resize and restyle the sidebar scoreboard").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         hideNumbers.named("Hide numbers").description("Hide the red score numbers on the right"),
         showTitle.named("Show title").description("Show the scoreboard's title"),
         textShadow.named("Text shadow").description("Draw a shadow under the text"),
         titleColor.named("Title background").description("Fill behind the title"),
         layout.prop());
   }

   // Defaults are set before the settings load, so saved choices still win.
   private static ModLayout createLayout() {
      ModLayout layout = new ModLayout(200, 200);
      layout.bgColor.value = 0x4C000000;
      layout.renderBackground = false;
      return layout;
   }

   /** While on, the vanilla sidebar is hidden and this HUD draws it instead. */
   public static boolean replacesVanilla() {
      return enabled.value;
   }

   public void placeDefault(int screenWidth, int screenHeight) {
      layout.x.value = Math.max(0, (int)(screenWidth - layout.width * layout.scale.value) - 2);
      layout.y.value = (int)((screenHeight - layout.height * layout.scale.value) / 2);
   }

   private static Objective sidebar(Scoreboard scoreboard, LocalPlayer player) {
      PlayerTeam team = scoreboard.getPlayersTeam(player.getScoreboardName());
      if (team != null) {
         DisplaySlot slot = org.vexclient.impl.compat.McCompat.teamSidebarSlot(team);
         if (slot != null) {
            Objective objective = scoreboard.getDisplayObjective(slot);
            if (objective != null) {
               return objective;
            }
         }
      }
      return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
   }

   public void renderHud(RenderScope scope) {
      ClientLevel level = VexClient.client.level;
      LocalPlayer player = VexClient.client.player;
      if (level == null || player == null) {
         return;
      }

      Scoreboard scoreboard = level.getScoreboard();
      Objective objective = sidebar(scoreboard, player);
      if (objective == null) {
         layout.width = 0;
         layout.height = 0;
         return;
      }

      List<Component[]> rows = new ArrayList<>();
      scoreboard.listPlayerScores(objective).stream().filter(entry -> !entry.isHidden()).sorted(ORDER).limit(MAX_LINES).forEach(entry -> {
         Component name = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName());
         Component score = entry.formatValue(objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT));
         rows.add(new Component[]{name, score});
      });
      this.draw(scope, objective.getDisplayName(), rows);
   }

   public void renderDummy(RenderScope scope) {
      List<Component[]> rows = new ArrayList<>();
      String[] lines = {"§7Kills: §a12", "§7Deaths: §c3", "", "§eplay.example.net"};
      for (int i = 0; i < lines.length; ++i) {
         rows.add(new Component[]{Component.literal(lines[i]), Component.literal("§c" + (lines.length - i))});
      }
      this.draw(scope, Component.literal("§6§lSCOREBOARD"), rows);
   }

   private void draw(RenderScope scope, Component title, List<Component[]> rows) {
      if (!(scope instanceof RenderScopeImpl impl)) {
         return;
      }

      int width = showTitle.value ? RenderScopeImpl.componentWidth(title) : 0;
      for (Component[] row : rows) {
         int rowWidth = RenderScopeImpl.componentWidth(row[0]);
         if (!hideNumbers.value) {
            rowWidth += 12 + RenderScopeImpl.componentWidth(row[1]);
         }
         width = Math.max(width, rowWidth);
      }
      width += PAD * 2;

      int y = 0;
      if (showTitle.value) {
         scope.drawRectangle(0, 0, width, LINE + 2, titleColor.value);
         impl.drawComponent(title, (width - RenderScopeImpl.componentWidth(title)) / 2, 1, -1, textShadow.value);
         y = LINE + 2;
      }

      scope.drawRectangle(0, y, width, rows.size() * LINE, layout.bgColor.value);
      for (Component[] row : rows) {
         impl.drawComponent(row[0], PAD, y, -1, textShadow.value);
         if (!hideNumbers.value) {
            impl.drawComponent(row[1], width - PAD - RenderScopeImpl.componentWidth(row[1]), y, -1, textShadow.value);
         }
         y += LINE;
      }

      layout.width = width;
      layout.height = y;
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
}
