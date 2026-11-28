package org.vexclient.mod.mods;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import net.minecraft.util.Util;
import org.vexclient.common.provider.FeatureProvider;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class PingMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final ModLayout layout = new ModLayout(60, Fonts.getHeight());

   public PingMod() {
      super((new ModSpec("Ping Display", "ping")).description("Displays ping to the server").version("v0.2.0").tags("HUD").requires(Providers.feature::network), enabled.named("Enabled"), layout.prop());
   }

   /** How often to measure (twice a second); the tab list's ping only updates every ~30 seconds. */
   private static final long PING_INTERVAL_MS = 500L;
   /** Last measured round trip in ms, or -1 until a reply comes back. */
   private static volatile int measured = -1;
   private static long lastSent;

   /** Sends a ping to the server twice a second while this HUD is on. */
   public void tick() {
      ClientPacketListener connection = Minecraft.getInstance().getConnection();
      if (connection == null) {
         measured = -1;
         return;
      }
      long now = Util.getMillis();
      if (now - lastSent >= PING_INTERVAL_MS) {
         lastSent = now;
         connection.send(new ServerboundPingRequestPacket(now));
      }
   }

   /** The server answered a ping sent at {@code sentAt} (Util.getMillis time). */
   public static void onPong(long sentAt) {
      long roundTrip = Util.getMillis() - sentAt;
      if (roundTrip >= 0 && roundTrip < 60_000L) {
         measured = (int)roundTrip;
      }
   }

   public void renderHud(RenderScope scope) {
      // Measured ping when we have one; otherwise the tab list's (some servers ignore ping requests).
      this.renderPing(measured >= 0 ? measured : Providers.feature.network().getPing(), scope);
   }

   public void renderDummy(RenderScope scope) {
      this.renderPing(10, scope);
   }

   private void renderPing(int ping, RenderScope scope) {
      String text = ping + " ms";
      scope.drawText(text, 0, 0, layout.font.value, layout.fgColor.value);
      layout.width = Fonts.getWidth(text, layout.font.value);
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
