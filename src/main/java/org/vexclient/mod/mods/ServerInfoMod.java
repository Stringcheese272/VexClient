package org.vexclient.mod.mods;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.ui.RenderScopeImpl;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/** The server you're on: its icon, address and MOTD. */
public class ServerInfoMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showIcon = Property.bool(true);
   private static final BoolProperty showMotd = Property.bool(true);
   private static final ModLayout layout = new ModLayout(200, 40);
   private static final int ICON = 40;
   private static final int GAP = 6;
   private static byte[] iconBytes;
   private static IdentifierRef iconTexture;

   public ServerInfoMod() {
      super((new ModSpec("Server IP", "serverip")).description("Shows the server address, MOTD and icon").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showIcon.named("Show icon").description("Show the server's icon"),
         showMotd.named("Show MOTD").description("Show the server's message of the day"),
         layout.prop());
   }

   /** Turns the server's PNG icon into a texture, once per icon. */
   private static IdentifierRef serverIcon(ServerData server) {
      byte[] bytes = server.getIconBytes();
      if (bytes == null) {
         return null;
      }
      if (!Arrays.equals(bytes, iconBytes)) {
         iconBytes = bytes;
         if (iconTexture != null) {
            // Free the last server's icon.
            Providers.vex.releaseTexture(iconTexture);
         }
         iconTexture = null;
         try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image != null) {
               IdentifierRef id = IdentifierRef.ofVex("server_icon/" + Integer.toHexString(Arrays.hashCode(bytes)));
               Providers.vex.registerBufferedImageTexture(id, image);
               iconTexture = id;
            }
         } catch (Exception e) {
            Providers.vex.logError("Couldn't read the server icon", e);
         }
      }
      return iconTexture;
   }

   public void renderHud(RenderScope scope) {
      ServerData server = VexClient.client.getCurrentServer();
      if (server == null) {
         this.draw(scope, null, VexClient.client.isLocalServer() ? "Singleplayer" : "Not connected", null);
      } else {
         this.draw(scope, serverIcon(server), server.ip, server.motd);
      }
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, null, "play.example.net", Component.literal("§bA Minecraft Server §7- §aJoin now!"));
   }

   private void draw(RenderScope scope, IdentifierRef icon, String address, Component motd) {
      int x = 0;
      if (showIcon.value) {
         if (icon != null) {
            scope.drawTexture(icon, 0, 0, 0.0F, 0.0F, ICON, ICON, 64, 64, 64, 64);
         } else {
            org.vexclient.ui.resources.Logo.draw(scope, 0, 0, ICON);
         }
         x = ICON + GAP;
      }

      int width = x + Fonts.getWidth(address, layout.font.value);
      scope.drawText(address, x, 0, layout.font.value, layout.fgColor.value);
      int height = Fonts.getHeight();
      if (showMotd.value && motd != null && scope instanceof RenderScopeImpl impl) {
         int y = Fonts.getHeight() + 2;
         // The MOTD can have up to two lines; draw each with its colours.
         for (Component line : splitLines(motd)) {
            impl.drawComponent(line, x, y, layout.fgColor.value, true);
            width = Math.max(width, x + RenderScopeImpl.componentWidth(line));
            y += Fonts.getHeight() + 2;
         }
         height = y - 2;
      }

      layout.width = width;
      layout.height = Math.max(height, showIcon.value ? ICON : 0);
   }

   /** Splits a component on line breaks while keeping each part's style. */
   private static java.util.List<Component> splitLines(Component text) {
      java.util.List<Component> lines = new java.util.ArrayList<>();
      net.minecraft.network.chat.MutableComponent[] current = {Component.empty()};
      text.visit((style, part) -> {
         String[] pieces = part.split("\n", -1);
         for (int i = 0; i < pieces.length; ++i) {
            if (i > 0) {
               lines.add(current[0]);
               current[0] = Component.empty();
            }
            if (!pieces[i].isEmpty()) {
               current[0].append(Component.literal(pieces[i]).setStyle(style));
            }
         }
         return java.util.Optional.empty();
      }, net.minecraft.network.chat.Style.EMPTY);
      lines.add(current[0]);
      lines.removeIf(line -> line.getString().isBlank());
      return lines.size() > 2 ? lines.subList(0, 2) : lines;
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
