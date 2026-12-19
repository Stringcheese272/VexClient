package org.vexclient.ui.components.inputs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.vexclient.config.ConfigManager;
import org.vexclient.config.property.FloatProperty;

public class FloatInput extends Input {
   public FloatProperty prop;

   public FloatInput(FloatProperty prop) {
      this.width = 96;
      this.height = 32;
      this.prop = prop;
      this.text = format(prop.value);
   }

   private static String format(float value) {
      return (new BigDecimal(Float.toString(value))).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
   }

   public void charTyped(char chr) {
      if ((Character.isDigit(chr) || chr == '.' || chr == '-' && this.cursorPosition == 0) && this.text.length() < 10) {
         if (this.text.equals("0") && this.cursorPosition == 1) {
            this.text = "" + chr;
         } else {
            this.text = this.text.substring(0, this.cursorPosition) + chr + this.text.substring(this.cursorPosition);

            try {
               this.prop.value = this.text.isEmpty() ? 0.0F : Float.parseFloat(this.text);
               ++this.cursorPosition;
            } catch (Exception e) {
               e.printStackTrace();
            }
         }
      }

   }

   public void backspace() {
      try {
         if (this.text.length() == 0) {
            this.text = "0";
            this.cursorPosition = 1;
         }

         this.prop.value = Float.parseFloat(this.text);
         ConfigManager.save();
      } catch (Exception e) {
         e.printStackTrace();
      }

   }

   public void checkReset() {
      if (this.prop.isReset) {
         this.text = format(this.prop.value);
         this.cursorPosition = 0;
         this.prop.isReset = false;
      }

   }
}
