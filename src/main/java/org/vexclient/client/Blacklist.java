package org.vexclient.client;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.vexclient.common.provider.Providers;
import org.vexclient.ui.Toasts;

/**
 * Closes the game for accounts the VexClient server has blacklisted: when logging in is refused,
 * or when the server says this player was just blacklisted while playing. The account is also
 * remembered on this computer, so the game closes at launch even before the server answers.
 */
public final class Blacklist {
   /** Start of the server's error message when it refuses a blacklisted account. */
   public static final String ERROR_PREFIX = "blacklisted:";
   private static final long CLOSE_DELAY_MS = 5000L;
   private static volatile boolean closing;

   private Blacklist() {
   }

   private static Path flagFile() {
      return FabricLoader.getInstance().getGameDir().resolve("vexclient").resolve(".blacklisted");
   }

   /** The server refused or kicked this account: tell the player, then close the game. */
   public static void kick(UUID account, String reason) {
      remember(account);
      if (closing) {
         return;
      }
      closing = true;
      String why = reason == null || reason.isBlank() ? "" : " Reason: " + reason.trim();
      Providers.vex.logError("This account is blacklisted from VexClient; closing the game." + why);
      Toasts.error("Blacklisted from VexClient", "This account can't use VexClient. The game will close." + why);
      Thread closer = new Thread(() -> {
         try {
            Thread.sleep(CLOSE_DELAY_MS);
         } catch (InterruptedException ignored) {
         }
         Minecraft mc = Minecraft.getInstance();
         mc.execute(mc::stop);
      }, "VexClient-Blacklist");
      closer.setDaemon(true);
      closer.start();
   }

   /** Called at launch: closes the game right away if this account was blacklisted last time. */
   public static void checkRemembered(UUID account) {
      if (account == null) {
         return;
      }
      try {
         Path file = flagFile();
         if (Files.exists(file) && Files.readString(file, StandardCharsets.UTF_8).contains(account.toString())) {
            kick(account, null);
         }
      } catch (Exception ignored) {
      }
   }

   /** The server let this account in: forget any old blacklist on this computer. */
   public static void clear(UUID account) {
      try {
         Path file = flagFile();
         if (account != null && Files.exists(file)) {
            String kept = Files.readString(file, StandardCharsets.UTF_8).replace(account.toString(), "").trim();
            if (kept.isEmpty()) {
               Files.delete(file);
            } else {
               Files.writeString(file, kept, StandardCharsets.UTF_8);
            }
         }
      } catch (Exception ignored) {
      }
   }

   private static void remember(UUID account) {
      if (account == null) {
         return;
      }
      try {
         Path file = flagFile();
         Files.createDirectories(file.getParent());
         String old = Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
         if (!old.contains(account.toString())) {
            Files.writeString(file, (old.trim() + "\n" + account).trim(), StandardCharsets.UTF_8);
         }
      } catch (Exception ignored) {
      }
   }
}
