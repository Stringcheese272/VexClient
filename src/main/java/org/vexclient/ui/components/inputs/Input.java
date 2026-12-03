package org.vexclient.ui.components.inputs;

import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Fonts;

public abstract class Input extends Element {
   String text = "";
   public int cursorPosition = 0;

   /** Puts text in the box (cursor at the end), without calling its change handler. */
   public void setText(String value) {
      this.text = value == null ? "" : value;
      this.cursorPosition = this.text.length();
   }
   protected float textScale = 0.68F;
   protected int textX = 10;

   public abstract void checkReset();

   public abstract void backspace();

   public boolean validateBackspace() {
      return true;
   }

   public void keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 259) {
         if (this.cursorPosition > 0 && this.validateBackspace()) {
            String var10001 = this.text.substring(0, this.cursorPosition - 1);
            this.text = var10001 + this.text.substring(this.cursorPosition);
            --this.cursorPosition;
            this.backspace();
         }
      } else if (keyCode == 263) {
         if (this.cursorPosition > 0) {
            --this.cursorPosition;
         }
      } else if (keyCode == 262 && this.cursorPosition < this.text.length()) {
         ++this.cursorPosition;
      }

   }

   public void click(int mouseX, int mouseY) {
      mouseX -= this.textX;
      int scrollOffset = this.getScrollOffset();
      String visibleText = this.text.substring(scrollOffset);
      int newCursorPos = scrollOffset;
      float textWidth = 0.0F;

      for(int i = 0; i < visibleText.length(); ++i) {
         textWidth = (float)Fonts.getWidth(visibleText.substring(0, i + 1), Theme.FONT.value) * this.textScale;
         if (textWidth > (float)mouseX) {
            break;
         }

         ++newCursorPos;
      }

      this.cursorPosition = newCursorPos;
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      this.checkReset();
      Field.drawBox(renderScope, this.width, this.height, ctx.isHovering(), this.focused);
      this.drawText(renderScope);
   }

   protected void drawText(RenderScope renderScope) {
      int textHeight = (int)((float)Fonts.getHeight() * this.textScale);
      int textY = Field.textY(this.height, this.textScale);
      int scrollOffset = this.getScrollOffset();
      String visibleText = this.getVisibleText(scrollOffset);
      renderScope.drawText(this.textScale, visibleText, this.textX, textY, Theme.FONT.value, Theme.FOREGROUND.value);
      if (this.focused) {
         renderScope.drawRectangle(this.getCursorX(visibleText, scrollOffset), textY - 1, 1, textHeight + 2, Theme.ACCENT.value);
      }

   }

   protected int getCursorX(String visibleText, int scrollOffset) {
      return this.textX + (int)((float)Fonts.getWidth(visibleText.substring(0, this.cursorPosition - scrollOffset), Theme.FONT.value) * this.textScale);
   }

   private float getTextSpace() {
      return (float)(this.width - this.textX * 2) / this.textScale;
   }

   protected int getScrollOffset() {
      if (this.text.isEmpty()) {
         return 0;
      } else {
         int offset = 0;

         for(float maxWidth = this.getTextSpace(); offset < this.cursorPosition; ++offset) {
            String visibleText = this.text.substring(offset, this.cursorPosition);
            if (!((float)Fonts.getWidth(visibleText, Theme.FONT.value) > maxWidth)) {
               break;
            }
         }

         return offset;
      }
   }

   protected String getVisibleText(int scrollOffset) {
      String visibleText = this.text.substring(scrollOffset);

      for(int i = 1; i <= visibleText.length(); ++i) {
         if ((float)Fonts.getWidth(visibleText.substring(0, i), Theme.FONT.value) > this.getTextSpace()) {
            return visibleText.substring(0, i - 1);
         }
      }

      return visibleText;
   }
}
