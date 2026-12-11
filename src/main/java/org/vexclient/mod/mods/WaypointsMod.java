package org.vexclient.mod.mods;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Waypoints: press a key to mark where you're standing. Each mark shows as a beam with its name and
 * distance, seen through walls. They're kept per server / world and dimension, in
 * config/vexclient-waypoints.json, and can be renamed or deleted in the Waypoints screen.
 */
public class WaypointsMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final KeybindingProperty addKey = Property.keybinding(66);
   private static final KeybindingProperty removeKey = Property.keybinding(-1);
   private static final KeybindingProperty menuKey = Property.keybinding(74);
   private static final BoolProperty nameNew = Property.bool(true);
   private static final BoolProperty deathPoints = Property.bool(true);
   private static final BoolProperty beams = Property.bool(true);
   private static final BoolProperty showDistance = Property.bool(true);
   private static final FloatProperty labelSize = Property.floatProp(1.0F).range(0.5F, 3.0F, 0.1F).unit("×");
   private static final int[] COLORS = {0xFF4FB3FF, 0xFFFF5555, 0xFF55FF55, 0xFFFFD040, 0xFFD070FF, 0xFFFF9030, 0xFF40E0D0};
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vexclient-waypoints.json");

   public static final class Waypoint {
      public String name;
      public int x, y, z, color;

      Waypoint(String name, int x, int y, int z, int color) {
         this.name = name;
         this.x = x;
         this.y = y;
         this.z = z;
         this.color = color;
      }
   }

   /** World key -> waypoints. */
   private static Map<String, List<Waypoint>> all;
   private static boolean wasDead;

   public WaypointsMod() {
      super((new ModSpec("Waypoints", "waypoints")).description("Mark places and see them through walls").version("v0.2.0").tags("Utility"),
         enabled.named("Enabled"),
         addKey.named("Add waypoint key").description("Marks where you're standing"),
         removeKey.named("Remove nearest key").description("Removes the waypoint closest to you"),
         menuKey.named("Waypoints menu key").description("Opens the list of waypoints here, to rename or delete them"),
         nameNew.named("Name new waypoints").description("Open the waypoints menu to type a name when you add one"),
         deathPoints.named("Death waypoints").description("Mark where you die"),
         beams.named("Beams").description("Draw a beam of light up from each waypoint"),
         showDistance.named("Show distance").description("Show how far away each waypoint is"),
         labelSize.named("Label size").description("How big the names are"));
   }

   /** Which server or world (and dimension) you're in, or null when not in one. */
   private static String worldKey() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      }
      String where;
      if (mc.getSingleplayerServer() != null) {
         // The save's folder, so two worlds with the same name keep their own waypoints.
         where = "save:" + saveFolder();
      } else if (mc.getCurrentServer() != null) {
         where = "server:" + serverAddress();
      } else {
         where = "unknown";
      }
      String key = where + "|" + mc.level.dimension().identifier();
      if (mc.getSingleplayerServer() != null && !all().containsKey(key)) {
         // Waypoints saved by v0.1.0 were keyed by the world's display name: move them over.
         String old = "world:" + mc.getSingleplayerServer().getWorldData().getLevelName() + "|" + mc.level.dimension().identifier();
         List<Waypoint> moved = all().remove(old);
         if (moved != null) {
            all().put(key, moved);
            save();
         }
      }
      return key;
   }

   private static String saveFolder() {
      Path root = Minecraft.getInstance().getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
      Path name = root.getFileName();
      return name == null ? root.toString() : name.toString();
   }

   private static String serverAddress() {
      String ip = Minecraft.getInstance().getCurrentServer().ip.toLowerCase().trim();
      return ip.endsWith(":25565") ? ip.substring(0, ip.length() - 6) : ip;
   }

   /** Where you are, for the waypoints menu: the world or server, and the dimension. */
   public static String placeName() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return "Not in a world";
      }
      String where = mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName() : mc.getCurrentServer() != null ? serverAddress() : "This world";
      String dim = mc.level.dimension().identifier().getPath().replace('_', ' ');
      return where + "  ·  " + Character.toUpperCase(dim.charAt(0)) + dim.substring(1);
   }

   private static Map<String, List<Waypoint>> all() {
      if (all == null) {
         all = new HashMap<>();
         try {
            if (Files.exists(FILE)) {
               Map<String, List<Waypoint>> read = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), new TypeToken<Map<String, List<Waypoint>>>() {}.getType());
               if (read != null) {
                  all.putAll(read);
               }
            }
         } catch (Exception e) {
            VexClient.LOGGER.warn("Couldn't read waypoints", e);
         }
      }
      return all;
   }

   public static void save() {
      try {
         Files.writeString(FILE, GSON.toJson(all()), StandardCharsets.UTF_8);
      } catch (Exception e) {
         VexClient.LOGGER.warn("Couldn't save waypoints", e);
      }
   }

   /** The waypoints of the world/server and dimension you're in (changes to it are kept after save()). */
   public static List<Waypoint> here() {
      String key = worldKey();
      return key == null ? List.of() : all().computeIfAbsent(key, k -> new ArrayList<>());
   }

   /** Marks where you're standing; returns the new waypoint (null when not in a world). */
   public static Waypoint add(String name) {
      Minecraft mc = Minecraft.getInstance();
      List<Waypoint> list = here();
      if (mc.player == null || worldKey() == null) {
         return null;
      }
      Waypoint w = new Waypoint(name, mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ(), COLORS[list.size() % COLORS.length]);
      list.add(w);
      save();
      return w;
   }

   public static void remove(Waypoint w) {
      if (here().remove(w)) {
         save();
      }
   }

   /** Opens the waypoints menu; with a waypoint given, its name box is ready to type in. */
   public static void openMenu(Waypoint rename) {
      org.vexclient.common.provider.Providers.vex.getClient().setScreen((org.vexclient.ui.VexScreen)org.vexclient.ui.screens.WaypointsScreen.open(rename));
   }

   public void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return;
      }
      boolean free = org.vexclient.impl.ui.Screens.current() == null;
      if (addKey.wasKeyPressed() && free) {
         Waypoint w = add("Waypoint " + (here().size() + 1));
         if (w != null && nameNew.value) {
            openMenu(w);
            return;
         }
      }
      if (menuKey.wasKeyPressed() && free) {
         openMenu(null);
         return;
      }
      if (removeKey.wasKeyPressed() && free) {
         List<Waypoint> list = here();
         Waypoint nearest = null;
         double best = Double.MAX_VALUE;
         for (Waypoint w : list) {
            double d = mc.player.distanceToSqr(w.x + 0.5, w.y, w.z + 0.5);
            if (d < best) {
               best = d;
               nearest = w;
            }
         }
         if (nearest != null) {
            list.remove(nearest);
            save();
         }
      }
      boolean dead = mc.player.isDeadOrDying();
      if (dead && !wasDead && deathPoints.value) {
         add("Death");
      }
      wasDead = dead;
   }

   /** Draws the waypoints; called while Minecraft collects the frame's debug shapes. */
   public static void emit() {
      Minecraft mc = Minecraft.getInstance();
      if (!enabled.value || mc.player == null || mc.level == null) {
         return;
      }
      Vec3 eye = mc.player.getEyePosition();
      for (Waypoint w : here()) {
         Vec3 at = new Vec3(w.x + 0.5, w.y + 1.0, w.z + 0.5);
         if (beams.value) {
            Gizmos.cuboid(new AABB(w.x + 0.35, w.y, w.z + 0.35, w.x + 0.65, mc.level.getMaxY() + 1, w.z + 0.65), GizmoStyle.fill(w.color & 0x00FFFFFF | 0x50000000));
         }
         Gizmos.cuboid(new AABB(w.x, w.y, w.z, w.x + 1, w.y + 0.05, w.z + 1), GizmoStyle.fill(w.color & 0x00FFFFFF | 0x90000000)).setAlwaysOnTop();
         double dist = eye.distanceTo(at);
         String text = showDistance.value ? w.name + " (" + Math.round(dist) + "m)" : w.name;
         // Far waypoints are drawn closer, on the same line of sight, so their labels stay readable.
         double shown = Math.min(dist, 16.0);
         Vec3 labelAt = dist < 0.01 ? at : eye.add(at.subtract(eye).scale(shown / dist));
         float scale = (float)(labelSize.value * Math.max(0.6, shown / 8.0)) * 0.5F;
         Gizmos.billboardText(text, labelAt, TextGizmo.Style.forColorAndCentered(w.color).withScale(scale)).setAlwaysOnTop();
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
