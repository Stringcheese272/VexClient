package org.vexclient.ui.components;

import java.util.ArrayList;
import java.util.List;
import org.vexclient.config.Theme;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModManager;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/**
 * Lets the user drag and resize enabled HUD mods. All coordinates are unscaled GUI coordinates,
 * the same space the in-game HUD is drawn in.
 */
public class HudLayoutEditor {
   private static final int HANDLE_REACH = 4;
   private static final float LABEL_SCALE = 0.4F;
   private final List<HudMod> hudMods = new ArrayList<>();
   private HudMod draggingMod = null;
   private boolean resizing = false;
   private int offsetX;
   private int offsetY;

   public HudLayoutEditor() {
      for(Mod m : ModManager.ENABLED_MODS) {
         if (m.isEnabled() && m instanceof HudMod hudMod) {
            this.hudMods.add(hudMod);
         }
      }
   }

   public boolean hasHuds() {
      return !this.hudMods.isEmpty();
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      }

      HudMod mod = this.getModAt(mouseX, mouseY);
      if (mod == null) {
         return false;
      }

      ModLayout dim = mod.getDimensions();
      this.draggingMod = mod;
      this.resizing = isOnHandle(mouseX, mouseY, dim);
      this.offsetX = (int)(mouseX - (double)(this.resizing ? right(dim) : dim.x.value));
      this.offsetY = (int)(mouseY - (double)(this.resizing ? bottom(dim) : dim.y.value));
      return true;
   }

   public boolean mouseReleased(int button) {
      if (button == 0 && this.draggingMod != null) {
         this.draggingMod = null;
         this.resizing = false;
         return true;
      }
      return false;
   }

   public boolean mouseDragged(double mouseX, double mouseY, int screenWidth, int screenHeight) {
      if (this.draggingMod == null) {
         return false;
      }

      ModLayout dim = this.draggingMod.getDimensions();
      if (this.resizing) {
         float scale = (float)(mouseX - (double)this.offsetX - (double)dim.x.value) / (float)dim.width;
         float min = dim.scale.min != null ? dim.scale.min : 0.5F;
         float max = dim.scale.max != null ? dim.scale.max : 4.0F;
         dim.scale.value = Math.max(min, Math.min(max, scale));
      } else {
         dim.x.value = (int)mouseX - this.offsetX;
         dim.y.value = (int)mouseY - this.offsetY;
      }

      keepOnScreen(dim, screenWidth, screenHeight);
      return true;
   }

   /** @param allowHover false when the cursor is over other UI, so HUDs underneath don't highlight */
   public void render(RenderScope renderScope, double mouseX, double mouseY, boolean allowHover) {
      HudMod hovered = this.draggingMod != null ? this.draggingMod : (allowHover ? this.getModAt(mouseX, mouseY) : null);

      for(HudMod mod : this.hudMods) {
         ModLayout dim = mod.getDimensions();
         renderScope.getMatrixStack().push();
         renderScope.getMatrixStack().translate((float)dim.x.value, (float)dim.y.value);
         renderScope.getMatrixStack().scale(dim.scale.value, dim.scale.value);
         HudModPreview.draw(renderScope, mod);
         renderScope.getMatrixStack().pop();
         drawFrame(renderScope, mod, dim, mod == hovered);
      }
   }


   private static void drawFrame(RenderScope renderScope, HudMod mod, ModLayout dim, boolean active) {
      int x = dim.x.value;
      int y = dim.y.value;
      int w = right(dim) - x;
      int h = bottom(dim) - y;
      // Every HUD gets a VexClient-accent tint so it stands out from the game; the one under the mouse more so.
      int color = active ? Theme.ACCENT.value : Theme.withAlpha(0.7F, Theme.ACCENT.value);
      renderScope.drawRectangle(x, y, w, h, Theme.withAlpha(active ? 0.32F : 0.18F, Theme.ACCENT.value));

      renderScope.drawBorder(x - 1, y - 1, w + 2, h + 2, color);
      renderScope.drawRectangle(x + w - 2, y + h - 2, 4, 4, color);
      if (active && mod instanceof Mod named) {
         int labelHeight = (int)((float)Fonts.getHeight() * LABEL_SCALE);
         int labelY = y - labelHeight - 4 < 0 ? y + h + 4 : y - labelHeight - 4;
         renderScope.drawText(LABEL_SCALE, named.getName(), x, labelY, Theme.FONT.value, Theme.FOREGROUND.value);
      }
   }

   private HudMod getModAt(double mouseX, double mouseY) {
      for(int i = this.hudMods.size() - 1; i >= 0; --i) {
         ModLayout dim = this.hudMods.get(i).getDimensions();
         if (isOnHandle(mouseX, mouseY, dim) || isInside(mouseX, mouseY, dim)) {
            return this.hudMods.get(i);
         }
      }
      return null;
   }

   private static void keepOnScreen(ModLayout dim, int screenWidth, int screenHeight) {
      int w = right(dim) - dim.x.value;
      int h = bottom(dim) - dim.y.value;
      dim.x.value = Math.max(0, Math.min(dim.x.value, screenWidth - w));
      dim.y.value = Math.max(0, Math.min(dim.y.value, screenHeight - h));
   }

   private static int right(ModLayout dim) {
      return dim.x.value + (int)((float)dim.width * dim.scale.value);
   }

   private static int bottom(ModLayout dim) {
      return dim.y.value + (int)((float)dim.height * dim.scale.value);
   }

   private static boolean isInside(double mouseX, double mouseY, ModLayout dim) {
      return mouseX >= (double)dim.x.value && mouseX <= (double)right(dim) && mouseY >= (double)dim.y.value && mouseY <= (double)bottom(dim);
   }

   private static boolean isOnHandle(double mouseX, double mouseY, ModLayout dim) {
      return Math.abs(mouseX - (double)right(dim)) <= (double)HANDLE_REACH && Math.abs(mouseY - (double)bottom(dim)) <= (double)HANDLE_REACH;
   }
}
