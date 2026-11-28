package org.vexclient.ui.components.inputs;

import java.util.function.Consumer;
import org.vexclient.config.Theme;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;

/** A plain text box with a placeholder, a length limit and Ctrl+V paste. */
public class TextInput extends Input {
   private static final int KEY_V = 86;
   private static final int KEY_ENTER = 257;
   private static final int MOD_CONTROL = 2;
   private final String placeholder;
   private final int maxLength;
   private final Consumer<String> onChange;
   private Runnable onEnter = () -> {};

   public TextInput(String placeholder, int maxLength, int width, Consumer<String> onChange) {
      this.placeholder = placeholder;
      this.maxLength = maxLength;
      this.onChange = onChange;
      this.width = width;
      this.height = 34;
   }

   public TextInput text(String text) {
      this.text = text == null ? "" : text.length() > this.maxLength ? text.substring(0, this.maxLength) : text;
      this.cursorPosition = this.text.length();
      return this;
   }

   public TextInput onEnter(Runnable onEnter) {
      this.onEnter = onEnter;
      return this;
   }

   public String getText() {
      return this.text;
   }

   public void charTyped(char chr) {
      if (this.text.length() < this.maxLength && chr >= ' ' && chr != '§') {
         this.text = this.text.substring(0, this.cursorPosition) + chr + this.text.substring(this.cursorPosition);
         ++this.cursorPosition;
         this.onChange.accept(this.text);
      }
   }

   public void keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == KEY_V && (modifiers & MOD_CONTROL) != 0) {
         String clip = net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard();
         if (clip != null) {
            String clean = clip.replaceAll("[\\r\\n\\t§]", "").trim();
            String joined = this.text.substring(0, this.cursorPosition) + clean + this.text.substring(this.cursorPosition);
            this.text(joined);
            this.onChange.accept(this.text);
         }
         return;
      }
      if (keyCode == KEY_ENTER) {
         this.onEnter.run();
         return;
      }
      super.keyPressed(keyCode, scanCode, modifiers);
   }

   public void backspace() {
      this.onChange.accept(this.text);
   }

   public void checkReset() {
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      Field.drawBox(renderScope, this.width, this.height, ctx.isHovering(), this.focused);
      if (this.text.isEmpty() && !this.focused) {
         renderScope.drawText(this.textScale, this.placeholder, this.textX, Field.textY(this.height, this.textScale), Theme.getBodyFont(), Theme.getMutedFg());
      } else {
         this.drawText(renderScope);
      }
   }
}
