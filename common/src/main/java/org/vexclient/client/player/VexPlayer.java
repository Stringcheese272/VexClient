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
   /** The VexClient cape they're wearing (e.g. "vexplus_gold"), or null. Everyone using VexClient sees it. */
   public final String cape;
   /** Hat, wings and pets they're wearing (cosmetic ids from models.json), or null. */
   public final String hat;
   public final String wings;
   /** The pet on the left shoulder. */
   public final String pet;
   /** The pet on the right shoulder. */
   public final String pet2;
   private final long fetched = System.currentTimeMillis();

   public VexPlayer(UUID uuid, String name) {
      this(uuid, name, null, null);
   }

   public VexPlayer(UUID uuid, String name, String role) {
      this(uuid, name, role, null);
   }

   public VexPlayer(UUID uuid, String name, String role, String cape) {
      this(uuid, name, role, cape, null, null, null, null);
   }

   public VexPlayer(UUID uuid, String name, String role, String cape, String hat, String wings, String pet, String pet2) {
      this.uuid = uuid;
      this.name = name;
      this.role = role;
      this.cape = cape;
      this.hat = hat;
      this.wings = wings;
      this.pet = pet;
      this.pet2 = pet2;
   }

   /** A copy wearing a different cape (after picking one in the Locker). */
   public VexPlayer withCape(String cape) {
      return this.withSlot("cape", cape);
   }

   /**
    * A copy wearing something else in one slot ("cape", "hat", "wings", "pet" or "pet2"; null or "" takes
    * it off). A pet put on one shoulder leaves the other, as on the server.
    */
   public VexPlayer withSlot(String slot, String id) {
      String v = id == null || id.isEmpty() ? null : id;
      String pet = "pet".equals(slot) ? v : this.pet;
      String pet2 = "pet2".equals(slot) ? v : this.pet2;
      if (v != null && "pet".equals(slot) && v.equals(pet2)) {
         pet2 = null;
      } else if (v != null && "pet2".equals(slot) && v.equals(pet)) {
         pet = null;
      }
      return new VexPlayer(this.uuid, this.name, this.role,
         "cape".equals(slot) ? v : this.cape, "hat".equals(slot) ? v : this.hat,
         "wings".equals(slot) ? v : this.wings, pet, pet2);
   }

   /** What's in a slot ("cape", "hat", "wings", "pet" or "pet2"), or null. */
   public String inSlot(String slot) {
      return switch (slot) {
         case "cape" -> this.cape;
         case "hat" -> this.hat;
         case "wings" -> this.wings;
         case "pet" -> this.pet;
         case "pet2" -> this.pet2;
         default -> null;
      };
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
