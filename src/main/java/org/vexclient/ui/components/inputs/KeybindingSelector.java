package org.vexclient.ui.components.inputs;

import org.vexclient.common.provider.Providers;
import org.vexclient.config.Theme;
import org.vexclient.config.property.KeybindingProperty;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;

public class KeybindingSelector extends Element {
   /** The selector currently waiting for input, so screens can hand it non-left mouse clicks. */
   private static KeybindingSelector listening;
   KeybindingProperty prop;

   public KeybindingSelector(KeybindingProperty prop) {
      this.prop = prop;
      this.width = 96;
      this.height = 32;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      Field.drawBox(renderScope, this.width, this.height, ctx.isHovering(), this.focused);
      if (this.focused) {
         listening = this;
         Field.drawCenteredText(renderScope, "Press a key", this.width, this.height, Theme.getBodyFont(), Theme.getMutedFg());
      } else {
         Field.drawCenteredText(renderScope, this.getKeyLabel(), this.width, this.height, Theme.FONT.value, Theme.FOREGROUND.value);
      }
   }

   private String getKeyLabel() {
      if (this.prop.value == -1) {
         return "None";
      } else if (KeybindingProperty.isMouse(this.prop.value)) {
         int button = this.prop.value - KeybindingProperty.MOUSE_OFFSET;
         switch (button) {
            case 1 -> {
               return "RMB";
            }
            case 2 -> {
               return "MMB";
            }
            default -> {
               return "MOUSE " + (button + 1);
            }
         }
      } else {
         String name = Providers.GLFW.getKeyName(this.prop.value);
         return name != null ? name.toUpperCase() : "Key " + this.prop.value;
      }
   }

   public void keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 259) {
         this.prop.value = -1;
      } else {
         this.prop.value = keyCode;
      }

      this.focused = false;
   }

   /**
    * Binds a non-left mouse button to the selector that is waiting for input.
    * Left click stays reserved for UI interaction.
    * @return true if the click was consumed
    */
   public static boolean captureMouseButton(int button) {
      KeybindingSelector selector = listening;
      if (button == 0 || selector == null || !selector.focused) {
         return false;
      } else {
         selector.prop.value = KeybindingProperty.mouse(button);
         selector.focused = false;
         listening = null;
         return true;
      }
   }
}
