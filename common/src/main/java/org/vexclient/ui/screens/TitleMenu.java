package org.vexclient.ui.screens;

import java.util.List;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.game.MinecraftClientRef;
import org.vexclient.config.AnimationConfig;
import org.vexclient.config.Config;
import org.vexclient.config.Theme;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.anim.Animation;
import org.vexclient.ui.anim.Fade;
import org.vexclient.ui.anim.SlideFade;
import org.vexclient.ui.anim.SlideY;
import org.vexclient.ui.components.AccountChip;
import org.vexclient.ui.components.Dock;
import org.vexclient.ui.elements.AnimationStagger;
import org.vexclient.ui.elements.Button;
import org.vexclient.ui.elements.IconButton;
import org.vexclient.ui.elements.ImageTexture;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

public class TitleMenu extends VexScreen {
   private static final int LOGO = 98;
   private static final int WORDMARK_WIDTH = 98;
   private static final int WORDMARK_HEIGHT = 10;
   private static final int WORDMARK_Y = 88;
   private static final int MENUS_GAP = 14;
   private static final int COLUMN_WIDTH = 280;
   private static final int BUTTON_HEIGHT = 36;
   private static final int GAP = 8;
   private static final int EDGE = 14;
   private static final int TOP_EDGE = 10;
   private static final int QUIT_SIZE = 32;
   private static final int STEP_ACCOUNT = 0;
   private static final int STEP_QUIT = 1;
   private static final int STEP_LOGO = 2;
   private static final int STEP_MENUS = 3;
   private static final int STEP_VERSION = 5;
   private static final int STEP_DOCK = 6;
   private static final float VERSION_SCALE = 0.5F;
   private static final float VERSION_ALPHA = 0.6F;

   public TitleMenu() {
      super("Title Menu");
   }

   protected FloatProperty getScaleSetting() {
      return Config.titleScale;
   }

   public void ui() {
      this.blurBackground = false;
      int menusHeight = 80;
      int blockHeight = 112 + menusHeight;
      int top = (this.height - blockHeight) / 2 - 20;
      this.draw((new ImageTexture(Config.getLogo())).dimensions(98, 98).position((this.width - 98) / 2, top).animation(step(new SlideY(AnimationConfig.logo, -20), 2)));
      this.draw((new ImageTexture(Textures.LOGO_TEXT)).dimensions(98, 10).position((this.width - 98) / 2, top + 88).animation(step(new Fade(AnimationConfig.logo.duration.value), 2)));
      AnimationStagger menus = (new AnimationStagger(AnimationConfig.mainMenu)).after(stepDelay(3));
      addMenuButton(menus, (new Button("Singleplayer", () -> Providers.vex.getClient().setScreen(MinecraftClientRef.MinecraftScreen.SelectWorld))).dimensions(280, 36).position(0, 0));
      addMenuButton(menus, (new Button("Multiplayer", () -> Providers.vex.getClient().setScreen(MinecraftClientRef.MinecraftScreen.Multiplayer))).dimensions(280, 36).position(0, 44));
      this.draw(menus.position((this.width - 280) / 2, top + 98 + 14));
      this.draw((new AccountChip()).position(10, 10).animation(step(new SlideFade(AnimationConfig.mainMenu, 8), 0)));
      this.draw((new IconButton(Textures.ICON_CLOSE, () -> Providers.vex.getClient().scheduleStop())).dimensions(32, 32).position(this.width - 10 - 32, 10).animation(step(new SlideFade(AnimationConfig.mainMenu, 8), 1)));
      java.util.List<Dock.Item> dockItems = new java.util.ArrayList<>(List.of(new Dock.Item(Textures.logo(), () -> Providers.vex.getClient().setScreen((VexScreen)(new ClientSettings()))), new Dock.Item(Textures.ICON_MODS, () -> Providers.vex.getClient().setScreen((VexScreen)(new ModMenu()))), new Dock.Item(Textures.ICON_SETTINGS, () -> Providers.vex.getClient().setScreen(MinecraftClientRef.MinecraftScreen.Options))));
      if (org.vexclient.impl.ui.ModMenuCompat.isInstalled()) {
         dockItems.add(new Dock.Item(Textures.ICON_MOD_MENU, () -> Providers.vex.getClient().setScreen(MinecraftClientRef.MinecraftScreen.ModMenu)));
      }
      Dock dock = new Dock(dockItems);
      this.draw(dock.position((this.width - dock.width) / 2, this.height - 14 - 40).animation(step(new SlideFade(AnimationConfig.mainMenu, -12), 6)));
      String version = getVersionText();
      int versionHeight = (int)((float)Fonts.getHeight() * 0.5F);
      this.draw((new Label(() -> version, 0.5F, Theme::getBodyFont, () -> Theme.withAlpha(0.6F, Theme.getMutedFg()))).position(14, this.height - 14 - versionHeight).animation(step(new Fade(AnimationConfig.mainMenu), 5)));
   }

   private static int stepDelay(int step) {
      return Config.stagger.value ? step * AnimationConfig.mainMenu.stagger.value : 0;
   }

   private static Animation step(Animation animation, int step) {
      animation.delay = stepDelay(step);
      return animation;
   }

   private static String getVersionText() {
      String[] version = Providers.vex.getModVersion().split("\\+", 2);
      String text = "VexClient " + version[0];
      return version.length > 1 ? text + " · " + version[1] : text;
   }

   private static void addMenuButton(AnimationStagger stagger, Element button) {
      stagger.draw(button.animation(new SlideFade(AnimationConfig.mainMenu, -10)));
   }

   /** Like vanilla's title screen: Esc does nothing (closing it would just reopen it and replay the intro). */
   public boolean shouldCloseOnEsc() {
      return false;
   }
}
