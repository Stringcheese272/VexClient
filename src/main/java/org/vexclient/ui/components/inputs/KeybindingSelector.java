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
         return name != null ? name.toUpperCase() : specialKeyName(this.prop.value);
      }
   }

   /** Names for keys that don't type a character (GLFW key codes). */
   private static String specialKeyName(int key) {
      if (key >= 290 && key <= 314) {
         return "F" + (key - 289);
      }
      if (key >= 320 && key <= 329) {
         return "NUM " + (key - 320);
      }
      return switch (key) {
         case 32 -> "SPACE";
         case 256 -> "ESC";
         case 257 -> "ENTER";
         case 258 -> "TAB";
         case 260 -> "INSERT";
         case 261 -> "DELETE";
         case 262 -> "RIGHT";
         case 263 -> "LEFT";
         case 264 -> "DOWN";
         case 265 -> "UP";
         case 266 -> "PAGE UP";
         case 267 -> "PAGE DOWN";
         case 268 -> "HOME";
         case 269 -> "END";
         case 280 -> "CAPS LOCK";
         case 281 -> "SCROLL LOCK";
         case 282 -> "NUM LOCK";
         case 283 -> "PRINT SCREEN";
         case 284 -> "PAUSE";
         case 335 -> "NUM ENTER";
         case 340 -> "L SHIFT";
         case 341 -> "L CTRL";
         case 342 -> "L ALT";
         case 343 -> "L WIN";
         case 344 -> "R SHIFT";
         case 345 -> "R CTRL";
         case 346 -> "R ALT";
         case 347 -> "R WIN";
         case 348 -> "MENU";
         default -> "Key " + key;
      };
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
