package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** How long you've been playing: in this world or server, or since the game started. */
public class PlaytimeMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty since = Property.select(0, "This world", "Game start");
   private static final BoolProperty showLabel = Property.bool(true);
   private static final ModLayout layout = new ModLayout(80, 18);
   private static final long GAME_START = System.currentTimeMillis();
   /** When you joined the current world or server, or 0 when not in one. */
   private static long joined;

   public PlaytimeMod() {
      super((new ModSpec("Playtime", "playtime")).description("Shows how long you've been playing").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         since.named("Count from").description("Since you joined this world or server, or since you opened the game"),
         showLabel.named("Show label").description("Show \"Playtime:\" before the time"),
         layout.prop());
   }

   public void tick() {
      boolean inWorld = VexClient.client.level != null;
      if (inWorld && joined == 0L) {
         joined = System.currentTimeMillis();
      } else if (!inWorld) {
         joined = 0L;
      }
   }

   public void renderHud(RenderScope scope) {
      long start = since.value == 1 ? GAME_START : joined;
      this.draw(scope, start == 0L ? 0L : System.currentTimeMillis() - start);
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, 4_215_000L);
   }

   private void draw(RenderScope scope, long millis) {
      String text = (showLabel.value ? "Playtime: " : "") + format(millis);
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
      layout.height = 18;
   }

   /** 1:05:12, or 5:12 under an hour. */
   static String format(long millis) {
      long seconds = millis / 1000L;
      long h = seconds / 3600L, m = seconds / 60L % 60L, s = seconds % 60L;
      return h > 0L ? String.format("%d:%02d:%02d", h, m, s) : String.format("%d:%02d", m, s);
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
