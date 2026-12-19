package org.vexclient.client;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.vexclient.client.player.VexPlayer;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.game.MinecraftClientRef;

/** Connection to the VexClient server: logs in with Mojang and looks up which players use the client. */
public class ServiceClient {
   /** The backend answers on all of these; they're tried in order, starting with the last one that worked. */
   private static final String[] SERVER_URIS = System.getProperty("vexclient.serverUri") != null
      ? new String[] { System.getProperty("vexclient.serverUri") }
      : new String[] { "wss://service.vexclient.dev", "wss://backend.vexclient.dev", "wss://backendsvr.vexclient.dev", "wss://vexsvr.cheesework.dev", "wss://vexbackend.cheesework.dev" };
   private static volatile int preferredServer = 0;
   private static final long CONNECT_TIMEOUT_SECONDS = 10L;
   private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10L);
   private static final long MIN_RECONNECT_DELAY_MS = 1000L;
   private static final long MAX_RECONNECT_DELAY_MS = 60000L;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();
   private static volatile ServerConnection connection;
   public static volatile UUID uuid;
   private static final AtomicBoolean CONNECTING = new AtomicBoolean();
   private static volatile boolean stopping = false;

   private enum ConnectResult {
      CONNECTED,
      GIVE_UP,
      RETRY
   }

   public static void initialize() {
      if (OfflineMode.isEnabled()) {
         Providers.vex.logInfo("Offline account: not connecting to the VexClient server");
         return;
      }

      Providers.vex.getClient().onClientStopping(() -> {
         stopping = true;
         ServerConnection current = connection;
         connection = null;
         if (current != null) {
            current.close();
         }
      });
      connectInBackground();
   }

   public static boolean isConnected() {
      return connection != null;
   }

   private static void connectInBackground() {
      if (!stopping && CONNECTING.compareAndSet(false, true)) {
         Thread thread = new Thread(() -> {
            boolean connected = false;
            try {
               connected = connectLoop();
            } finally {
               CONNECTING.set(false);
            }

            if (connected && connection == null) {
               connectInBackground();
            }
         }, "VexClient-Connect");
         thread.setDaemon(true);
         thread.start();
      }
   }

   private static boolean connectLoop() {
      long delay = MIN_RECONNECT_DELAY_MS;

      while (!stopping) {
         switch (connectOnce()) {
            case CONNECTED -> {
               Providers.vex.logInfo("Connected to the VexClient server");
               return true;
            }
            case GIVE_UP -> {
               Providers.vex.logError("Failed to authenticate with the VexClient server");
               return false;
            }
            case RETRY -> {
               Providers.vex.logError("VexClient server unavailable, retrying in " + delay / 1000L + "s");
               try {
                  Thread.sleep(delay);
               } catch (InterruptedException e) {
                  return false;
               }
               delay = Math.min(delay * 2L, MAX_RECONNECT_DELAY_MS);
            }
         }
      }

      return false;
   }

   private static ConnectResult connectOnce() {
      MinecraftClientRef client = Providers.vex.getClient();
      String accessToken = client.getAccessToken();
      UUID playerUuid = client.getUuid();
      String username = client.getUsername();
      if (accessToken == null || playerUuid == null || username == null) {
         Providers.vex.logError("No active Minecraft session found");
         return ConnectResult.GIVE_UP;
      }

      uuid = playerUuid;
      // Blacklisted last time on this computer: close now, even if the server can't be reached.
      Blacklist.checkRemembered(playerUuid);
      ServerConnection opened = null;
      for (int i = 0; i < SERVER_URIS.length && opened == null; i++) {
         int n = (preferredServer + i) % SERVER_URIS.length;
         try {
            opened = ServerConnection.connect(HTTP, SERVER_URIS[n], CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            preferredServer = n;
         } catch (Exception e) {
            Providers.vex.logError("Unable to connect to " + SERVER_URIS[n] + ": " + rootMessage(e));
         }
      }
      if (opened == null) {
         return ConnectResult.RETRY;
      }
      final ServerConnection c = opened;

      try {
         // 1. Get a one-time challenge, 2. prove to Mojang we own this account, 3. let the server check with Mojang.
         String serverId;
         try {
            serverId = c.request("auth_challenge", username, REQUEST_TIMEOUT).get().asText();
         } catch (ExecutionException e) {
            c.close();
            if (e.getCause() instanceof ServerConnection.ServerErrorException rejected) {
               Providers.vex.logError("VexClient server rejected authentication: " + rejected.getMessage());
               return ConnectResult.GIVE_UP;
            }
            Providers.vex.logError("Authentication failed: " + rootMessage(e));
            return ConnectResult.RETRY;
         }

         switch (MojangSession.join(HTTP, accessToken, playerUuid, serverId)) {
            case REJECTED -> {
               c.close();
               Providers.vex.logError("Mojang rejected the Minecraft session");
               return ConnectResult.GIVE_UP;
            }
            case FAILED -> {
               c.close();
               Providers.vex.logError("Unable to reach the Mojang session server");
               return ConnectResult.RETRY;
            }
            default -> {
            }
         }

         try {
            JsonNode me = c.request("auth_verify", null, REQUEST_TIMEOUT).get();
            myRole = roleFrom(me);
            myCape = capeFrom(me);
            myMe = me;
         } catch (ExecutionException e) {
            c.close();
            if (e.getCause() instanceof ServerConnection.ServerErrorException rejected && rejected.getMessage() != null && rejected.getMessage().startsWith(Blacklist.ERROR_PREFIX)) {
               Blacklist.kick(playerUuid, rejected.getMessage().substring(Blacklist.ERROR_PREFIX.length()));
               return ConnectResult.GIVE_UP;
            }
            Providers.vex.logError("Authentication failed: " + rootMessage(e));
            return ConnectResult.RETRY;
         }
         Blacklist.clear(playerUuid);
      } catch (InterruptedException e) {
         c.close();
         return ConnectResult.GIVE_UP;
      }

      VexPlayer.clear();
      VexPlayer.set(playerFrom(playerUuid, username, myRole, myMe));
      // Another user came into view and announced themselves.
      c.onNotification("player", data -> {
         if (data != null) {
            try {
               String role = data.hasNonNull("role") ? roleFrom(data) : roleFrom(data.path("player"));
               VexPlayer.set(playerFrom(UUID.fromString(data.path("uuid").asText()), data.path("name").asText(), role, data.path("player")));
            } catch (IllegalArgumentException ignored) {
            }
         }
      });

      // This account was blacklisted while playing: close the game.
      c.onNotification("blacklisted", data -> Blacklist.kick(playerUuid, data == null ? null : data.path("reason").asText(null)));

      // New cosmetics were put on the website: fetch them now rather than at the next launch.
      c.onNotification("cosmetics", data -> org.vexclient.impl.cosmetics.CosmeticAssets.changed());

      // Coins, locker or outfit changed somewhere else (the launcher, the store, another game): the "player"
      // notification already put the new outfit on; show it to players nearby and reload an open cosmetics screen.
      c.onNotification("locker", data -> net.minecraft.client.Minecraft.getInstance().execute(() -> {
         org.vexclient.ui.screens.CosmeticsScreen.announce();
         if (net.minecraft.client.Minecraft.getInstance().screen instanceof org.vexclient.impl.ui.VexScreenFabric open
               && open.screen instanceof org.vexclient.ui.screens.CosmeticsScreen locker) {
            locker.reloadFromServer();
         }
      }));

      if (stopping) {
         c.close();
         return ConnectResult.GIVE_UP;
      }

      connection = c;
      // (Re)connected, often after the server restarted for new items: see if there are new cosmetics.
      org.vexclient.impl.cosmetics.CosmeticAssets.changed();
      c.onClose(() -> onDisconnected(c));
      return ConnectResult.CONNECTED;
   }

   private static void onDisconnected(ServerConnection closed) {
      if (connection == closed) {
         connection = null;
         if (!stopping) {
            Providers.vex.logError("Disconnected from the VexClient server, reconnecting");
            connectInBackground();
         }
      }
   }

   private static String rootMessage(Throwable e) {
      while ((e instanceof CompletionException || e instanceof ExecutionException) && e.getCause() != null) {
         e = e.getCause();
      }
      return e.getClass().getSimpleName() + ": " + e.getMessage();
   }

   /**
    * Sends a request to the VexClient server. Fails with a readable message when not connected or
    * when the server refuses (the server's message, e.g. "No public profile has that ID").
    */
   public static java.util.concurrent.CompletableFuture<JsonNode> request(String method, Object data) {
      ServerConnection c = connection;
      if (c == null) {
         return java.util.concurrent.CompletableFuture.failedFuture(new IllegalStateException("Not connected to the VexClient server"));
      }
      return c.request(method, data, REQUEST_TIMEOUT);
   }

   /** A short, readable reason for a failed request. */
   public static String errorMessage(Throwable error) {
      while ((error instanceof CompletionException || error instanceof ExecutionException) && error.getCause() != null) {
         error = error.getCause();
      }
      if (error instanceof ServerConnection.ServerErrorException || error instanceof IllegalStateException) {
         return error.getMessage();
      }
      if (error instanceof java.util.concurrent.TimeoutException) {
         return "The VexClient server didn't answer; try again";
      }
      return "Something went wrong talking to the VexClient server";
   }

   /** Asks the server whether this player uses VexClient. Returns null if not. */
   public static VexPlayer getPlayer(UUID uuid, String name) throws Exception {
      ServerConnection c = connection;
      if (c == null) {
         throw new IllegalStateException("Not connected to the VexClient server");
      }

      JsonNode result = c.request("get_player", uuid.toString(), REQUEST_TIMEOUT).join();
      return result == null || result.isNull() ? null : playerFrom(uuid, name, roleFrom(result), result);
   }

   /** The role in a player payload from the server ("owner", "dev"), or null for none. */
   private static String roleFrom(JsonNode payload) {
      if (payload == null || !payload.hasNonNull("role")) {
         return null;
      }
      String role = payload.get("role").asText();
      return role.isEmpty() ? null : role;
   }

   /** The cape in a player payload ("vexplus_gold" and so on), or null for none. */
   private static String capeFrom(JsonNode payload) {
      if (payload == null || !payload.hasNonNull("cape")) {
         return null;
      }
      String cape = payload.get("cape").asText();
      return cape.matches("[a-z0-9_]{1,64}") ? cape : null;
   }

   /** A player from a payload: role, cape, hat, wings and pets (pet: left shoulder, pet2: right). */
   private static VexPlayer playerFrom(UUID uuid, String name, String role, JsonNode payload) {
      return new VexPlayer(uuid, name, role, capeFrom(payload), idFrom(payload, "hat"), idFrom(payload, "wings"), idFrom(payload, "pet"), idFrom(payload, "pet2"));
   }

   /** A cosmetic id in a payload field, or null for none. */
   private static String idFrom(JsonNode payload, String field) {
      if (payload == null || !payload.hasNonNull(field) || !payload.get(field).isTextual()) {
         return null;
      }
      String id = payload.get(field).asText();
      // A colour the player picked may follow: "hat_hair_bow#ff4fa0".
      return id.matches("[a-z0-9_]{1,64}(#[0-9a-f]{6})?") ? id : null;
   }

   private static volatile JsonNode myMe;
   private static volatile String myRole;
   private static volatile String myCape;
}
