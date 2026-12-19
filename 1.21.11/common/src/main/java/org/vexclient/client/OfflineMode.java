package org.vexclient.client;

/**
 * Offline mode: set by the VexClient launcher (-Dvexclient.offline=true) for offline accounts.
 * Nothing that talks to the VexClient servers (presence, roles, cosmetics) runs while it is on.
 */
public final class OfflineMode {
   private static final boolean ENABLED = Boolean.getBoolean("vexclient.offline");

   private OfflineMode() {
   }

   public static boolean isEnabled() {
      return ENABLED;
   }
}
