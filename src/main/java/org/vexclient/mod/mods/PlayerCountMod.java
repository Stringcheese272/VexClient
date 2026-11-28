package org.vexclient.mod.mods;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.HudText;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;

public class PlayerCountMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(100, 18);

   public PlayerCountMod() {
      super((new ModSpec("Player Count", "playercount")).description("Shows how many players are online").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      ClientPacketListener connection = VexClient.client.getConnection();
      HudText.line(scope, layout, "Players: " + (connection == null ? 0 : connection.getOnlinePlayers().size()));
   }

   public void renderDummy(RenderScope scope) {
      HudText.line(scope, layout, "Players: 24");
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
