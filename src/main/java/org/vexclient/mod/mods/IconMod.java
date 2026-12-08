package org.vexclient.mod.mods;

import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/** The VexClient logo on screen, optionally with the name next to it. */
public class IconMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showName = Property.bool(false);
   private static final ModLayout layout = new ModLayout(48, 48);
   private static final int SIZE = 48;

   public IconMod() {
      super((new ModSpec("Icon", "icon")).description("Shows the VexClient logo").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showName.named("Show name").description("Show \"VexClient\" next to the logo"),
         layout.prop());
   }

   public void renderHud(RenderScope scope) {
      scope.drawTexture(Textures.logo(), 0, 0, 0.0F, 0.0F, SIZE, SIZE, 400, 400, 400, 400, layout.fgColor.value);
      layout.width = SIZE;
      layout.height = SIZE;
      if (showName.value) {
         String name = "VexClient";
         scope.drawText(name, SIZE + 4, (SIZE - Fonts.getHeight()) / 2, layout.font.value, layout.fgColor.value);
         layout.width = SIZE + 4 + Fonts.getWidth(name, layout.font.value);
      }
   }

   public void renderDummy(RenderScope scope) {
      this.renderHud(scope);
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
