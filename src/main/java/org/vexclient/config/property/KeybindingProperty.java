package org.vexclient.config.property;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.vexclient.common.provider.Providers;

public class KeybindingProperty extends Property {
   public int value;
   public final int defaultValue;
   public boolean wasPressedLastTick = false;
   /** Bind values at or above this offset are mouse buttons (value = MOUSE_OFFSET + GLFW mouse button). */
   public static final int MOUSE_OFFSET = 1000;

   public KeybindingProperty(int defaultValue) {
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public void reset() {
      this.value = this.defaultValue;
      this.isReset = true;
   }

   public JsonNode toJson() {
      return JsonNodeFactory.instance.numberNode(this.value);
   }

   public void loadFromJson(JsonNode element) {
      if (element.isInt()) {
         this.value = element.intValue();
      }

   }

   public boolean isKeyPressed() {
      if (this.value == -1) {
         return false;
      } else {
         return isMouse(this.value) ? Providers.GLFW.isMouseButtonPressed(this.value - MOUSE_OFFSET) : Providers.GLFW.isKeyPressed(this.value);
      }
   }

   public static boolean isMouse(int value) {
      return value >= MOUSE_OFFSET;
   }

   public static int mouse(int button) {
      return MOUSE_OFFSET + button;
   }

   public boolean wasKeyPressed() {
      boolean pressed = this.isKeyPressed();
      boolean result = pressed && !this.wasPressedLastTick;
      this.wasPressedLastTick = pressed;
      return result;
   }

   public static int parseHexToInt(String hex) {
      hex = hex.replace("#", "");
      if (hex.length() == 6) {
         hex = "FF" + hex;
      }

      if (hex.length() != 8) {
         throw new IllegalArgumentException("Hex must be 6 or 8 chars long, got '" + hex + "'");
      } else {
         return (int)Long.parseLong(hex, 16);
      }
   }
}
