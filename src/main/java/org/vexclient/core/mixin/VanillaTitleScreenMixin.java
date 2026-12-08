package org.vexclient.core.mixin;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.components.Tooltip;
import org.vexclient.config.Config;
import org.vexclient.config.ConfigManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When the VexClient title screen is turned off, adds a small button next to "Singleplayer"
 * on the vanilla title screen that turns it back on.
 */
@Mixin(TitleScreen.class)
public abstract class VanillaTitleScreenMixin extends Screen {
   @Unique
   private static final Identifier VEX_ICON = Identifier.fromNamespaceAndPath("vexclient", "textures/logo/logo.png");
   private static final Identifier VEX_ICON_LEGACY = Identifier.fromNamespaceAndPath("vexclient", "textures/logo/logo_legacy.png");
   @Unique
   private static final int SIZE = 20;
   @Unique
   private Button vex$toggleButton;

   protected VanillaTitleScreenMixin() {
      super((Component)null);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void vex$addTitleScreenToggle(CallbackInfo ci) {
      this.vex$toggleButton = null;
      if (Config.vexTitleScreen.value) {
         return;
      }

      // Place it just right of the Singleplayer button; fall back to vanilla's usual spot.
      int x = this.width / 2 + 104;
      int y = this.height / 4 + 48;
      Component singleplayer = Component.translatable("menu.singleplayer");
      for (GuiEventListener child : this.children()) {
         if (child instanceof AbstractWidget widget && singleplayer.equals(widget.getMessage())) {
            x = widget.getX() + widget.getWidth() + 4;
            y = widget.getY();
            break;
         }
      }

      this.vex$toggleButton = Button.builder(Component.literal(""), button -> {
         Config.vexTitleScreen.value = true;
         ConfigManager.save();
         // Re-opening the title screen gets swapped for the VexClient one now that the setting is on.
         org.vexclient.impl.compat.McCompat.setScreen(new TitleScreen());
      }).bounds(x, y, SIZE, SIZE)
        .tooltip(Tooltip.create(Component.literal("Switch back to the VexClient title screen")))
        .build();
      this.addRenderableWidget(this.vex$toggleButton);
   }

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void vex$drawToggleIcon(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      Button button = this.vex$toggleButton;
      if (button == null || !button.visible) {
         return;
      }

      // The logo texture is 400x400 with the Vex centred; draw it scaled into the button.
      int icon = SIZE - 2;
      context.blit(RenderPipelines.GUI_TEXTURED, org.vexclient.config.Config.legacyLogo.value ? VEX_ICON_LEGACY : VEX_ICON, button.getX() + 1, button.getY() + 1, 0.0F, 0.0F, icon, icon, 400, 400, 400, 400);
   }
}
