package org.vexclient.ui.components.inputs;

import java.util.function.Consumer;
import org.vexclient.config.Theme;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.elements.Field;
import org.vexclient.ui.resources.Textures;

public class SearchInput extends Input {
   private static final int ICON_SIZE = 16;
   private static final int ICON_X = 12;
   private final String placeholder;
   private final Consumer<String> onChange;

   public SearchInput(String placeholder, Consumer<String> onChange) {
      this.placeholder = placeholder;
      this.onChange = onChange;
      this.textX = 36;
      this.width = 240;
      this.height = 36;
   }

   public void charTyped(char chr) {
      if (this.text.length() < 64) {
         this.text = this.text.substring(0, this.cursorPosition) + chr + this.text.substring(this.cursorPosition);
         ++this.cursorPosition;
         this.onChange.accept(this.text);
      }
   }

   public void backspace() {
      this.onChange.accept(this.text);
   }

   public void checkReset() {
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      Field.drawBox(renderScope, this.width, this.height, ctx.isHovering(), this.focused);
      renderScope.drawTexture(Textures.ICON_SEARCH, 12, (this.height - 16) / 2, 0.0F, 0.0F, 16, 16, Theme.getMutedFg());
      if (this.text.isEmpty() && !this.focused) {
         renderScope.drawText(this.textScale, this.placeholder, this.textX, Field.textY(this.height, this.textScale), Theme.getBodyFont(), Theme.getMutedFg());
      } else {
         this.drawText(renderScope);
      }
   }
}
