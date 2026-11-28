package org.vexclient.ui.screens;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.vexclient.common.provider.Providers;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.VexScreen;
import org.vexclient.ui.components.HudPreviewCard;
import org.vexclient.ui.components.ModHeader;
import org.vexclient.ui.components.PropertyList;
import org.vexclient.ui.elements.ActionButton;
import org.vexclient.ui.elements.Divider;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.elements.SwitchButton;
import org.vexclient.ui.resources.Textures;

public class ModSettings extends PanelScreen {
   private static final String ENABLED = "Enabled";
   private static final int HEADER_Y = 40;
   private static final int PREVIEW_WIDTH = 280;
   private static final int PREVIEW_MAX_HEIGHT = 220;
   private static final int COLUMN_GAP = 22;
   private final Mod mod;

   public ModSettings(Mod mod) {
      super(mod.getName() + " Settings", 0);
      this.mod = mod;
   }

   protected void panel() {
      this.draw((new ActionButton(Textures.ICON_CHEVRON_LEFT, "Mods", false, () -> Providers.vex.getClient().setScreen((VexScreen)(new ModMenu())))).position(this.contentX - 12, this.contentY - 4));
      int headerY = this.contentY + 40;
      Mod var10004 = this.mod;
      Objects.requireNonNull(var10004);
      SwitchButton enabled = new SwitchButton("Enabled", "Disabled", var10004::isEnabled, () -> this.mod.setEnabled(!this.mod.isEnabled()));
      int buttonY = headerY + (60 - enabled.height) / 2;
      this.draw(enabled.position(this.contentX + this.contentWidth - enabled.width, buttonY));
      ActionButton reset = new ActionButton(Textures.ICON_RESET, "Reset", true, this::reset);
      this.draw(reset.position(enabled.x - 10 - reset.width, buttonY));
      this.draw((new ModHeader(this.mod, reset.x - 16 - this.contentX)).position(this.contentX, headerY));
      int dividerY = headerY + 60 + 16;
      this.draw((new Divider(this.contentWidth)).position(this.contentX, dividerY));
      int bodyY = dividerY + 1;
      int bodyHeight = this.contentY + this.contentHeight - bodyY;
      int listWidth = this.contentWidth;
      Mod var10 = this.mod;
      if (var10 instanceof HudMod hudMod) {
         listWidth -= 302;
         this.draw((new HudPreviewCard(hudMod)).dimensions(280, Math.min(220, bodyHeight - 16)).position(this.contentX + this.contentWidth - 280, bodyY + 16));
      }

      Scroll scroll = (new Scroll(0)).noBackground();
      PropertyList.draw(scroll, this.mod.getConfig().getProperties(), Set.of("Enabled"), scrollContentWidth(listWidth), 0);
      this.draw(scroll.dimensions(scrollWidth(listWidth), bodyHeight).position(this.contentX, bodyY));
   }

   private void reset() {
      for(Map.Entry<String, Property> entry : this.mod.getConfig().getProperties().entrySet()) {
         if (!((String)entry.getKey()).equals("Enabled")) {
            ((Property)entry.getValue()).reset();
         }
      }

      this.init();
   }
}
