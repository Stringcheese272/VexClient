package org.vexclient.ui.components;

import java.util.List;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** One profile in a list: its name and details, and small action buttons on the right. */
public class ProfileRow extends Element {
   public static final int HEIGHT = 58;
   private static final int PADDING = 14;
   private static final int ACTION_HEIGHT = 26;
   private static final int ACTION_PADDING = 10;
   private static final int ACTION_GAP = 6;
   private static final float NAME_SCALE = 0.72F;
   private static final float DETAIL_SCALE = 0.54F;
   private static final float ACTION_SCALE = 0.56F;
   private final String name;
   private final String details;
   private final List<Action> actions;

   public ProfileRow(String name, String details, List<Action> actions, int width) {
      this.name = name;
      this.details = details;
      this.actions = actions;
      this.width = width;
      this.height = HEIGHT;
   }

   public void render(RenderScope scope, ElementContext ctx) {
      scope.drawRoundedRectangle(0, 0, this.width, HEIGHT, Theme.WIDGET_RADIUS.value, 1, Theme.PRIMARY.value, Theme.withAlpha(ctx.isHovering() ? 0.16F : 0.06F, Theme.FOREGROUND.value));
      int actionsLeft = this.actionX(0);
      int textWidth = actionsLeft - PADDING * 2;
      int nameHeight = (int)(Fonts.getHeight() * NAME_SCALE);
      int detailHeight = (int)(Fonts.getHeight() * DETAIL_SCALE);
      int nameY = (HEIGHT - nameHeight - 4 - detailHeight) / 2;
      scope.drawText(NAME_SCALE, Fonts.ellipsize(this.name, Theme.FONT.value, NAME_SCALE, textWidth), PADDING, nameY, Theme.FONT.value, Theme.FOREGROUND.value);
      scope.drawText(DETAIL_SCALE, Fonts.ellipsize(this.details, Theme.getBodyFont(), DETAIL_SCALE, textWidth), PADDING, nameY + nameHeight + 4, Theme.getBodyFont(), Theme.getMutedFg());

      int y = (HEIGHT - ACTION_HEIGHT) / 2;
      for (int i = 0; i < this.actions.size(); ++i) {
         Action action = this.actions.get(i);
         int x = this.actionX(i);
         int w = actionWidth(action);
         boolean hovered = ctx.isHovering(x, y, w, ACTION_HEIGHT);
         int fill;
         int text;
         if (action.primary()) {
            fill = hovered ? Theme.withAlpha(0.85F, Theme.ACCENT.value) : Theme.ACCENT.value;
            text = Theme.ACCENT_FG.value;
         } else {
            fill = Theme.withAlpha(hovered ? 0.14F : 0.07F, Theme.FOREGROUND.value);
            text = action.danger() ? 0xFFFF6B6B : Theme.PRIMARY_FG.value;
         }
         scope.drawRoundedRectangle(x, y, w, ACTION_HEIGHT, Math.max(2, Theme.WIDGET_RADIUS.value - 2), fill);
         int textY = y + (ACTION_HEIGHT - (int)(Fonts.getHeight() * ACTION_SCALE)) / 2;
         scope.drawText(ACTION_SCALE, action.label(), x + ACTION_PADDING, textY, Theme.FONT.value, text);
      }
   }

   public void click(int mouseX, int mouseY) {
      int y = (HEIGHT - ACTION_HEIGHT) / 2;
      if (mouseY < y || mouseY > y + ACTION_HEIGHT) {
         return;
      }
      for (int i = 0; i < this.actions.size(); ++i) {
         int x = this.actionX(i);
         if (mouseX >= x && mouseX <= x + actionWidth(this.actions.get(i))) {
            playClickSound();
            this.actions.get(i).onClick().run();
            return;
         }
      }
   }

   /** Actions are laid out right to left from the row's right edge, in list order. */
   private int actionX(int index) {
      int x = this.width - PADDING;
      for (int i = this.actions.size() - 1; i >= index; --i) {
         x -= actionWidth(this.actions.get(i)) + (i == this.actions.size() - 1 ? 0 : ACTION_GAP);
      }
      return x;
   }

   private static int actionWidth(Action action) {
      return ACTION_PADDING * 2 + (int)(Fonts.getWidth(action.label(), Theme.FONT.value) * ACTION_SCALE);
   }

   public static record Action(String label, boolean primary, boolean danger, Runnable onClick) {
      public static Action primary(String label, Runnable onClick) {
         return new Action(label, true, false, onClick);
      }

      public static Action normal(String label, Runnable onClick) {
         return new Action(label, false, false, onClick);
      }

      public static Action danger(String label, Runnable onClick) {
         return new Action(label, false, true, onClick);
      }
   }
}
