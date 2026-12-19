package org.vexclient.impl.ui;

import java.time.Duration;
import java.time.Instant;
import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.vexclient.impl.provider.Keys;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.VexScreen;

public class VexScreenFabric extends Screen implements VexScreen.ScreenProvider {
   protected static final Identifier PANORAMA = Identifier.fromNamespaceAndPath("vexclient", "textures/gui/title/background/panorama");
   public static final CubeMap PANORAMA_RENDERER;
   public static final PanoramaRenderer ROTATING_PANORAMA_RENDERER;
   public final VexScreen screen;
   private static volatile boolean panoramaReady;

   public static void preload(Minecraft client) {
      client.getTextureManager().registerAndLoad(PANORAMA, new CubeMapTexture(PANORAMA));
      panoramaReady = true;
   }

   public VexScreenFabric(VexScreen screen) {
      super(Component.literal(screen.title));
      screen.provider = this;
      this.screen = screen;
   }

   protected void init() {
      this.screen.init();
   }

   public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
      if (this.screen.start == null) {
         this.screen.start = Instant.now();
      }

      long elapsed = Duration.between(this.screen.start, Instant.now()).toMillis();
      this.screen.updateScale();
      org.vexclient.ui.resources.Density.set(this.screen.scale * (float)this.minecraft.getWindow().getWidth() / (float)Math.max(1, this.minecraft.getWindow().getGuiScaledWidth()));
      mouseX = (int)((float)mouseX / this.screen.scale);
      mouseY = (int)((float)mouseY / this.screen.scale);
      RenderScope renderScope = new RenderScopeImpl(context);
      this.screen.render(renderScope, mouseX, mouseY, delta, elapsed);
   }

   public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
      if (this.isShowingPanorama()) {
         ROTATING_PANORAMA_RENDERER.render(context, this.width, this.height, true);
      }

      if (this.screen.getBackgroundBlur() >= 1) {
         context.blurBeforeThisStratum();
      }

      if (this.minecraft.level != null) {
         this.renderMenuBackground(context);
      }

   }

   private boolean isShowingPanorama() {
      return panoramaReady && this.minecraft.level == null && this.minecraft.getCurrentServer() == null;
   }

   public boolean shouldCloseOnEsc() {
      return this.screen.shouldCloseOnEsc();
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      return this.screen.mouseClicked(click.x(), click.y(), Keys.mouseButtonToVex(click.button())) ? true : super.mouseClicked(click, doubled);
   }

   public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
      return this.screen.mouseDragged(click.x(), click.y(), Keys.mouseButtonToVex(click.button()), offsetX, offsetY) ? true : super.mouseDragged(click, offsetX, offsetY);
   }

   public boolean mouseReleased(MouseButtonEvent click) {
      return this.screen.mouseReleased(click.x(), click.y(), Keys.mouseButtonToVex(click.button())) ? true : super.mouseReleased(click);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      return this.screen.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount) ? true : super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public boolean keyPressed(KeyEvent input) {
      return this.screen.keyPressed(input.input(), input.scancode(), input.modifiers()) ? true : super.keyPressed(input);
   }

   public void resize(int screenWidth, int screenHeight) {
      this.screen.resize(screenWidth, screenHeight);
      super.resize(screenWidth, screenHeight);
   }

   public void onClose() {
      this.screen.onClose();
      super.onClose();
   }

   public void close() {
      this.onClose();
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   static {
      PANORAMA_RENDERER = new CubeMap(PANORAMA);
      ROTATING_PANORAMA_RENDERER = new PanoramaRenderer(PANORAMA_RENDERER);
      panoramaReady = false;
   }
}
