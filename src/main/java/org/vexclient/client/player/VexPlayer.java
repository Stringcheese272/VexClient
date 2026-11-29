package org.vexclient.client.player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.vexclient.client.ServiceClient;
import org.vexclient.common.provider.Providers;

public class VexPlayer {
   private static final Map<UUID, VexPlayer> PLAYERS = new ConcurrentHashMap();
   private static final Map<UUID, Long> NEXT_LOOKUP = new ConcurrentHashMap();
   private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();
   private static final long NOT_VEX_RECHECK_MS = 60000L;
   private static final long FAILED_LOOKUP_RETRY_MS = 5000L;
   private static final ExecutorService LOOKUPS = Executors.newSingleThreadExecutor((runnable) -> {
      Thread thread = new Thread(runnable, "VexPlayer-Worker");
      thread.setDaemon(true);
      return thread;
   });
   /** How often a known player's role is checked again, so role changes on the server show up. */
   private static final long ROLE_REFRESH_MS = 180000L;
   public final UUID uuid;
   public final String name;
   /** "owner", "dev" or null, as the VexClient server says. */
   public final String role;
   private final long fetched = System.currentTimeMillis();

   public VexPlayer(UUID uuid, String name) {
      this(uuid, name, null);
   }

   public VexPlayer(UUID uuid, String name, String role) {
      this.uuid = uuid;
      this.name = name;
      this.role = role;
   }

   public static VexPlayer get() {
      UUID self = ServiceClient.uuid;
      return self == null ? null : (VexPlayer)PLAYERS.get(self);
   }

   public static VexPlayer get(String name, UUID uuid) {
      if (uuid == null) {
         return null;
      } else {
         VexPlayer player = (VexPlayer)PLAYERS.get(uuid);
         if (player == null || System.currentTimeMillis() - player.fetched > ROLE_REFRESH_MS && !uuid.equals(ServiceClient.uuid)) {
            requestLookup(name, uuid);
         }

         return player;
      }
   }

   public static VexPlayer get(UUID uuid) {
      return get(Providers.vex.getClient().getPlayerListEntry(uuid), uuid);
   }

   public static VexPlayer get(String name) {
      return get(name, Providers.vex.getClient().getPlayerListEntryUUID(name));
   }

   public static void clear() {
      PLAYERS.clear();
      NEXT_LOOKUP.clear();
   }

   public static void set(VexPlayer player) {
      PLAYERS.put(player.uuid, player);
      NEXT_LOOKUP.remove(player.uuid);
   }

   private static void requestLookup(String name, UUID uuid) {
      if (ServiceClient.isConnected()) {
         Long next = (Long)NEXT_LOOKUP.get(uuid);
         if (next == null || System.currentTimeMillis() >= next) {
            if (PENDING.add(uuid)) {
               LOOKUPS.execute(() -> {
                  try {
                     VexPlayer player = ServiceClient.getPlayer(uuid, name);
                     if (player != null) {
                        set(player);
                     } else {
                        PLAYERS.remove(uuid);
                        NEXT_LOOKUP.put(uuid, System.currentTimeMillis() + 60000L);
                     }
                  } catch (Exception e) {
                     Providers.vex.logError("Failed to fetch player " + String.valueOf(uuid), e);
                     NEXT_LOOKUP.put(uuid, System.currentTimeMillis() + 5000L);
                  } finally {
                     PENDING.remove(uuid);
                  }

               });
            }
         }
      }
   }
}
