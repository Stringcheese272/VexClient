package org.vexclient.ui.components;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.vexclient.config.Theme;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.config.property.NamespaceProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.components.inputs.ColorInput;
import org.vexclient.ui.components.inputs.FloatInput;
import org.vexclient.ui.components.inputs.IntInput;
import org.vexclient.ui.components.inputs.KeybindingSelector;
import org.vexclient.ui.components.inputs.Select;
import org.vexclient.ui.components.inputs.Slider;
import org.vexclient.ui.components.inputs.Toggle;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.resources.Fonts;

public final class PropertyList {
   public static final int ROW_HEIGHT = 56;
   private static final int SECTION_GAP = 18;
   private static final float SECTION_SCALE = 0.6F;

   private PropertyList() {
   }

   public static int draw(Scroll scroll, Map<String, Property> properties, Set<String> skip, int width, int y) {
      for(Map.Entry<String, Property> entry : properties.entrySet()) {
         String name = (String)entry.getKey();
         Property prop = (Property)entry.getValue();
         if (!skip.contains(name)) {
            if (prop instanceof NamespaceProperty) {
               NamespaceProperty namespace = (NamespaceProperty)prop;
               y = drawSection(scroll, name, y + 18) + 4;
               y = draw(scroll, namespace.value, Set.of(), width, y);
            } else {
               Element control = createControl(prop);
               if (control != null) {
                  scroll.draw((new Row(Property.shownName(name, prop), prop.description, width, control.width)).position(0, y));
                  scroll.draw(control.position(width - control.width, y + (56 - control.height) / 2));
                  y += 56;
               }
            }
         }
      }

      return y;
   }

   public static int drawSection(Scroll scroll, String name, int y) {
      String title = name.toUpperCase(Locale.ROOT);
      scroll.draw((new Label(() -> title, 0.6F, () -> Theme.FONT.value, Theme::getMutedFg)).position(0, y));
      return y + (int)((float)Fonts.getHeight() * 0.6F);
   }

   private static Element createControl(Property prop) {
      if (prop instanceof BoolProperty p) {
         return new Toggle(p);
      } else if (prop instanceof ColorProperty p) {
         return new ColorInput(p);
      } else if (prop instanceof IntProperty p) {
         return (Element)(p.hasRange() ? Slider.of(p) : new IntInput(p));
      } else if (prop instanceof FloatProperty p) {
         return (Element)(p.hasRange() ? Slider.of(p) : new FloatInput(p));
      } else if (prop instanceof SelectProperty p) {
         return new Select(p);
      } else if (prop instanceof KeybindingProperty p) {
         return new KeybindingSelector(p);
      } else {
         return null;
      }
   }

   private static class Row extends Element {
      private static final float NAME_SCALE = 0.74F;
      private static final float DESCRIPTION_SCALE = 0.62F;
      private static final int LINE_GAP = 4;
      private final String name;
      private final String description;
      private final int controlWidth;

      Row(String name, String description, int width, int controlWidth) {
         this.name = name;
         this.description = description;
         this.controlWidth = controlWidth;
         this.width = width;
         this.height = 56;
      }

      public void render(RenderScope renderScope, ElementContext ctx) {
         int textWidth = this.width - this.controlWidth - 16;
         int nameHeight = (int)((float)Fonts.getHeight() * 0.74F);
         int descriptionHeight = (int)((float)Fonts.getHeight() * 0.62F);
         boolean described = !this.description.isEmpty();
         int blockHeight = described ? nameHeight + 4 + descriptionHeight : nameHeight;
         int nameY = (this.height - blockHeight) / 2;
         renderScope.drawText(0.74F, Fonts.ellipsize(this.name, Theme.FONT.value, 0.74F, textWidth), 0, nameY, Theme.FONT.value, Theme.FOREGROUND.value);
         if (described) {
            int font = Theme.getBodyFont();
            renderScope.drawText(0.62F, Fonts.ellipsize(this.description, font, 0.62F, textWidth), 0, nameY + nameHeight + 4, font, Theme.getMutedFg());
         }

         renderScope.drawRectangle(0, this.height - 1, this.width, 1, Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
      }
   }
}
