package org.vexclient.client.player;

import java.util.Map;
import java.util.UUID;
import org.vexclient.config.Config;

public class Roles {
   private static final Map<UUID, Role> ROLES;

   public static int getIconColor(UUID uuid) {
      Role role = (Role)ROLES.get(uuid);
      if (role == null) {
         return 16777215;
      } else {
         switch (role.ordinal()) {
            case 0 -> {
               return 11141120;
            }
            case 1 -> {
               return 16733525;
            }
            case 2 -> {
               return 16755200;
            }
            case 3 -> {
               return 5636095;
            }
            default -> {
               return 16777215;
            }
         }
      }
   }

   /** VexClient's own font for the icon, so it can't clash with other mods' glyphs in Minecraft's font. */
   public static final net.minecraft.network.chat.FontDescription ICON_FONT = new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("vexclient", "icon"));

   public static String getVexIndicator() {
      return "";
   }

   static {
      // Add your own staff here, e.g. Map.of(UUID.fromString("<your-uuid>"), Roles.Role.OWNER)
      ROLES = Map.of();
   }

   static enum Role {
      OWNER,
      ADMIN,
      PARTNER,
      CONTRIBUTOR;

      // $FF: synthetic method
      private static Role[] $values() {
         return new Role[]{OWNER, ADMIN, PARTNER, CONTRIBUTOR};
      }
   }
}
