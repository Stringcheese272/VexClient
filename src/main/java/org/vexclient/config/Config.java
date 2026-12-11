package org.vexclient.config;

import java.io.File;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.Property;
import org.vexclient.ui.resources.Textures;

public class Config {
   public static ConfigManager config;
   public static BoolProperty vexTitleScreen = Property.bool(true);
   public static BoolProperty vexWindowIcon = Property.bool(true);
   /** Use the original logo and badges instead of the current ones. */
   public static BoolProperty legacyLogo = Property.bool(false);
   /** Discord Rich Presence: "Playing VexClient", singleplayer or multiplayer. */
   public static BoolProperty discordPresence = Property.bool(true);
   public static BoolProperty stagger = Property.bool(true);
   public static IntProperty backgroundBlur = Property.integer(5).range(0, 10);
   public static IntProperty menuBlur = Property.integer(8).range(0, 20);
   public static IntProperty widgetBlur = Property.integer(6).range(0, 20);
   public static FloatProperty titleScale = guiScale();
   public static FloatProperty menuScale = guiScale();
   public static FloatProperty hudMenuScale = guiScale();
   static final String MENU_BLUR = "Menu blur";

   private static FloatProperty guiScale() {
      return Property.floatProp(1.0F).range(0.5F, 2.0F, 0.05F).unit("×");
   }

   public static boolean usesGlass() {
      boolean translucent = Theme.getPanelBg() >>> 24 < 255 || Theme.PRIMARY.value >>> 24 < 255;
      return translucent && (menuBlur.value > 0 || widgetBlur.value > 0);
   }

   public static IdentifierRef getLogo() {
      return Textures.logo();
   }

   public static void init() {
      File configFile = new File(Providers.vex.getClient().getRunDirectory(), "vex.json");
      config = new ConfigManager(configFile, "VexClient");
      config.property("VexClient title screen", vexTitleScreen, "Replace the title screen with VexClient's");
      config.property("VexClient window icon", vexWindowIcon, "Use the Vex as the game window's icon instead of Minecraft's");
      config.property("Legacy logo", legacyLogo, "Use VexClient's original logo and badges instead of the new ones");
      config.property("Discord presence", discordPresence, "Show \"Playing VexClient\" on your Discord profile, with whether you're in singleplayer or multiplayer");
      config.property("Stagger Animations", stagger, "Animate list items one after another");
      config.property("World blur", backgroundBlur, "How much the world or panorama behind VexClient's screens is blurred");
      config.property("Menu blur", menuBlur, "How much the game is blurred through translucent menus");
      config.property("Widget blur", widgetBlur, "How much the game is blurred through translucent buttons and the dock");
      config.property("Title screen scale", titleScale, "How big the title screen is, relative to Minecraft's GUI scale");
      config.property("Menu scale", menuScale, "How big the mods and settings menus are, relative to Minecraft's GUI scale");
      config.property("HUD menu scale", hudMenuScale, "How big the shift menu is, relative to Minecraft's GUI scale");
      Theme.init(config);
      AnimationConfig.init(config);
      org.vexclient.clips.ClipConfig.init(config);
   }
}
