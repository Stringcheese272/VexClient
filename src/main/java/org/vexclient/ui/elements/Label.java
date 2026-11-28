package org.vexclient.ui.elements;

import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

public class Label extends Element {
   private final Supplier<String> text;
   private final float textScale;
   private final IntSupplier font;
   private final IntSupplier color;

   public Label(Supplier<String> text, float textScale, IntSupplier font, IntSupplier color) {
      this.text = text;
      this.textScale = textScale;
      this.font = font;
      this.color = color;
      this.height = (int)((float)Fonts.getHeight() * textScale);
   }

   public void render(RenderScope renderScope, ElementContext ctx) {
      renderScope.drawText(this.textScale, (String)this.text.get(), 0, 0, this.font.getAsInt(), this.color.getAsInt());
   }
}
