package org.vexclient.mod.mods;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Totem Pops: shows how many totems each player has popped after their name on their nametag,
 * like "Name | -3". A player's count starts over when they die, and everyone's when you leave the
 * world or server.
 */
public class TotemPopsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(true);
   /** Clears everyone's pop counts. F10 by default, like the Totem Counter mod. */
   private static final KeybindingProperty resetKey = Property.keybinding(299);
   /** How many totems each player has popped since they last died. */
   private static final Map<UUID, Integer> PLAYER_POPS = new HashMap<>();

   public TotemPopsMod() {
      super((new ModSpec("Totem Pops", "totempops")).description("Shows how many totems players have popped on their nametags").version("v0.2.0").tags("Visuals"),
         enabled.named("Enabled"),
         resetKey.named("Reset key").description("Clear everyone's totem pop counts"));
   }

   /** Any player's totem just popped (its particles started). Counted even while off, so turning it on shows the right numbers. */
   public static void onAnyPop(Entity entity) {
      if (entity instanceof Player) {
         PLAYER_POPS.merge(entity.getUUID(), 1, Integer::sum);
      }
   }

   /**
    * What goes after a player's name on their nametag: " | -3", the number green after a pop or
    * two and red after many. Null when they haven't popped (or the mod is off).
    */
   public static Component nametagSuffix(UUID uuid) {
      Integer count = enabled.value ? PLAYER_POPS.get(uuid) : null;
      if (count == null || count <= 0) {
         return null;
      }
      return Component.literal(" | ").withStyle(ChatFormatting.GRAY)
         .append(Component.literal("-" + count).withStyle((style) -> style.withColor(popColor(count))));
   }

   private static int popColor(int count) {
      if (count <= 2) {
         return 0x55FF55;
      } else if (count <= 4) {
         return 0x00AA00;
      } else if (count <= 6) {
         return 0xFFFF55;
      } else if (count <= 8) {
         return 0xFFAA00;
      }
      return 0xFF5555;
   }

   /** Runs every tick: the reset key, and forgetting pops when you leave or a player dies. */
   public static void update() {
      if (VexClient.client.player == null || VexClient.client.level == null) {
         PLAYER_POPS.clear();
         return;
      }
      // Only while playing, so typing in chat doesn't trigger it.
      boolean pressed = enabled.value && org.vexclient.impl.compat.McCompat.screen() == null && resetKey.isKeyPressed();
      if (pressed && !resetKey.wasPressedLastTick) {
         PLAYER_POPS.clear();
         VexClient.client.player.sendOverlayMessage(Component.literal("Totem pops reset").withStyle(ChatFormatting.GRAY));
      }
      resetKey.wasPressedLastTick = pressed;
      if (!PLAYER_POPS.isEmpty()) {
         for (Player other : VexClient.client.level.players()) {
            if (other.isDeadOrDying()) {
               PLAYER_POPS.remove(other.getUUID());
            }
         }
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
