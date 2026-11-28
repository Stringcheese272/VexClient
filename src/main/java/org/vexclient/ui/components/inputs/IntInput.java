package org.vexclient.ui.components.inputs;

import org.vexclient.config.ConfigManager;
import org.vexclient.config.property.IntProperty;

public class IntInput extends Input {
   public IntProperty prop;

   public IntInput(IntProperty prop) {
      this.width = 96;
      this.height = 32;
      this.prop = prop;
      this.text = String.valueOf(prop.value);
   }

   public void charTyped(char chr) {
      if ((Character.isDigit(chr) || chr == '.' || chr == '-' && this.cursorPosition == 0) && this.text.length() < 10) {
         if (this.text.equals("0") && this.cursorPosition == 1) {
            this.text = "" + chr;
         } else {
            this.text = this.text.substring(0, this.cursorPosition) + chr + this.text.substring(this.cursorPosition);

            try {
               this.prop.value = this.text.isEmpty() ? 0 : Integer.parseInt(this.text);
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

         this.prop.value = Integer.parseInt(this.text);
         ConfigManager.save();
      } catch (Exception e) {
         e.printStackTrace();
      }

   }

   public void checkReset() {
      if (this.prop.isReset) {
         this.text = String.valueOf(this.prop.value);
         this.cursorPosition = 0;
         this.prop.isReset = false;
      }

   }
}
