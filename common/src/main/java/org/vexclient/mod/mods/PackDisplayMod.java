package org.vexclient.mod.mods;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.IoSupplier;
import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** Lists the resource packs you have turned on (not the built-in ones), with their icons. */
public class PackDisplayMod extends Mod implements HudMod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showTitle = Property.bool(true);
   private static final BoolProperty showIcons = Property.bool(true);
   private static final ModLayout layout = new ModLayout(160, 18);
   private static final int ICON = 18;
   private static final int GAP = 4;
   private static final int LINE_GAP = 2;
   /** Pack id -> its icon texture (empty if the pack has none). */
   private static final Map<String, Optional<IdentifierRef>> ICONS = new HashMap<>();

   public PackDisplayMod() {
      super((new ModSpec("Pack Display", "packs")).description("Lists the resource packs you're using").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showTitle.named("Show title").description("Show a \"Packs\" heading above the list"),
         showIcons.named("Show icons").description("Show each pack's icon"),
         layout.prop());
   }

   private record Entry(String name, IdentifierRef icon) {
   }

   /** Reads a pack's pack.png once and turns it into a texture. */
   private static IdentifierRef icon(Pack pack) {
      return ICONS.computeIfAbsent(pack.getId(), id -> {
         try (PackResources resources = pack.open()) {
            IoSupplier<InputStream> supplier = resources.getRootResource("pack.png");
            if (supplier != null) {
               try (InputStream in = supplier.get()) {
                  BufferedImage image = ImageIO.read(in);
                  if (image != null) {
                     IdentifierRef texture = IdentifierRef.ofVex("pack_icon/" + Integer.toHexString(id.hashCode()));
                     Providers.vex.registerBufferedImageTexture(texture, image);
                     return Optional.of(texture);
                  }
               }
            }
         } catch (Exception e) {
            Providers.vex.logError("Couldn't load the icon of pack " + id, e);
         }
         return Optional.empty();
      }).orElse(null);
   }

   public void renderHud(RenderScope scope) {
      List<Entry> entries = new ArrayList<>();
      for (Pack pack : VexClient.client.getResourcePackRepository().getSelectedPacks()) {
         String id = pack.getId();
         if (id.startsWith("file/") || id.startsWith("server")) {
            entries.add(new Entry(pack.getTitle().getString(), showIcons.value ? icon(pack) : null));
         }
      }
      // Highest priority (top of the selected list) first.
      Collections.reverse(entries);
      this.draw(scope, entries);
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, List.of(new Entry("Faithful 32x", null), new Entry("Dark Mode GUI", null)));
   }

   private void draw(RenderScope scope, List<Entry> entries) {
      int font = layout.font.value;
      int color = layout.fgColor.value;
      int y = 0;
      int width = 0;
      if (showTitle.value) {
         scope.drawText("Packs", 0, y, font, color);
         width = Fonts.getWidth("Packs", font);
         y += Fonts.getHeight() + LINE_GAP;
      }

      if (entries.isEmpty()) {
         scope.drawText("Default", 0, y, font, color);
         width = Math.max(width, Fonts.getWidth("Default", font));
         y += Fonts.getHeight() + LINE_GAP;
      }

      for (Entry entry : entries) {
         int x = 0;
         if (showIcons.value) {
            if (entry.icon() != null) {
               scope.drawTexture(entry.icon(), 0, y, 0.0F, 0.0F, ICON, ICON, 64, 64, 64, 64);
            }
            x = ICON + GAP;
         }
         scope.drawText(entry.name(), x, y, font, color);
         width = Math.max(width, x + Fonts.getWidth(entry.name(), font));
         y += Math.max(ICON, Fonts.getHeight()) + LINE_GAP;
      }

      layout.width = Math.max(width, 1);
      layout.height = Math.max(y - LINE_GAP, Fonts.getHeight());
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
