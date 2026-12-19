package org.vexclient.ui.screens;

import java.io.File;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.vexclient.clips.ClipConfig;
import org.vexclient.clips.ClipPlayer;
import org.vexclient.clips.ClipSaver;
import org.vexclient.clips.ClipTuner;
import org.vexclient.clips.Clips;
import org.vexclient.clips.Ffmpeg;
import org.vexclient.clips.ReplayBuffer;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.Theme;
import org.vexclient.ui.Element;
import org.vexclient.ui.ElementContext;
import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.components.ClipCard;
import org.vexclient.ui.components.PropertyList;
import org.vexclient.ui.components.SectionNav;
import org.vexclient.ui.components.Sidebar;
import org.vexclient.ui.components.VideoView;
import org.vexclient.ui.components.inputs.TextInput;
import org.vexclient.ui.elements.ActionButton;
import org.vexclient.ui.elements.Divider;
import org.vexclient.ui.elements.Label;
import org.vexclient.ui.elements.Scroll;
import org.vexclient.ui.elements.SwitchButton;
import org.vexclient.ui.resources.Fonts;
import org.vexclient.ui.resources.Textures;

/**
 * Clips: turn the instant replay on or off, save clips, browse and watch them, and change how
 * they're recorded.
 */
public class ClipsScreen extends PanelScreen {
   private static final int NAV_WIDTH = 170;
   private static final int NAV_GAP = 16;
   private static final int CARD_MIN = 180;
   private static final int CARD_GAP = 10;
   private static final int STATUS_HEIGHT = 50;

   private static Section section = Section.LIBRARY;
   private static ClipPlayer player;
   private static Clips.Clip open;
   private static boolean renaming;
   private static String renameText = "";
   private static boolean confirmDelete;
   private static String message = "";
   private static int libraryCount = -1;

   public ClipsScreen() {
      super("Clips", Sidebar.CLIPS);
      Clips.refresh();
   }

   protected void panel() {
      List<SectionNav.Item> items = Stream.of(Section.values()).map((s) -> new SectionNav.Item(s.icon, s.title)).toList();
      this.draw((new SectionNav("CLIPS", items, section.ordinal(), NAV_WIDTH, (i) -> {
         section = Section.values()[i];
         closePlayer();
         this.init();
      })).position(this.contentX, this.contentY + 4));
      int dividerX = this.contentX + NAV_WIDTH + NAV_GAP;
      this.draw((new Divider(1)).dimensions(1, this.panelHeight).position(dividerX, this.panelY));
      int x = dividerX + 1 + NAV_GAP + 4;
      int width = this.contentX + this.contentWidth - x;

      if (section == Section.LIBRARY && player != null && open != null) {
         this.drawPlayer(x, width);
         return;
      }
      this.draw((new Label(() -> section.title, 1.15F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(x, this.contentY + 2));
      this.draw((new Label(() -> section.description, 0.66F, Theme::getBodyFont, Theme::getMutedFg)).position(x, this.contentY + 28));
      ActionButton folder = new ActionButton(Textures.ICON_FOLDER, "Open folder", true, () -> Clips.showInFolder(null));
      this.draw(folder.position(x + width - folder.width, this.contentY + 4));

      int y = this.contentY + 58;
      this.draw(new ReplayStatus(width, this::init).position(x, y));
      y += STATUS_HEIGHT + 14;
      if (section == Section.LIBRARY) {
         this.drawLibrary(x, y, width);
      } else {
         this.draw(new TunerCard(width).position(x, y));
         y += STATUS_HEIGHT + 14;
         Scroll scroll = (new Scroll(0)).noBackground();
         PropertyList.draw(scroll, ClipConfig.config.getProperties(), Set.of("Instant replay"), scrollContentWidth(width), 0);
         this.draw(scroll.dimensions(scrollWidth(width), this.contentY + this.contentHeight - y).position(x, y));
      }
   }

   // ---------------- Library ----------------

   private void drawLibrary(int x, int y, int width) {
      List<Clips.Clip> clips = Clips.library();
      libraryCount = clips.size();
      Scroll list = (new Scroll(0)).noBackground();
      int listHeight = this.contentY + this.contentHeight - 18 - y;
      this.draw(list.dimensions(scrollWidth(width), listHeight).position(x, y));
      int inner = scrollContentWidth(width);
      if (clips.isEmpty()) {
         String text = ReplayBuffer.active() ? "No clips yet. Press your save clip key in game to keep what just happened." : "No clips yet. Turn on instant replay above, then press your save clip key in game.";
         list.draw((new Label(() -> text, 0.64F, Theme::getBodyFont, Theme::getMutedFg)).position(2, 8));
      } else {
         int columns = Math.max(1, (inner + CARD_GAP) / (CARD_MIN + CARD_GAP));
         int cardWidth = (inner - CARD_GAP * (columns - 1)) / columns;
         int cardHeight = ClipCard.heightFor(cardWidth);
         for (int i = 0; i < clips.size(); ++i) {
            Clips.Clip clip = clips.get(i);
            list.draw((new ClipCard(clip, cardWidth, () -> this.openClip(clip))).position(i % columns * (cardWidth + CARD_GAP), i / columns * (cardHeight + CARD_GAP)));
         }
      }
      String summary = clips.size() + (clips.size() == 1 ? " clip" : " clips") + "  ·  " + Clips.formatSize(Clips.totalBytes()) + (ClipConfig.storageLimit.value > 0 ? " of " + ClipConfig.storageLimit.value + " GB" : "");
      this.draw((new Label(() -> message.isEmpty() ? summary : message, 0.58F, Theme::getBodyFont, Theme::getMutedFg)).position(x, this.contentY + this.contentHeight - 10));
   }

   private void openClip(Clips.Clip clip) {
      closePlayer();
      open = clip;
      player = new ClipPlayer(clip.file());
      player.setPlaying(true);
      renaming = false;
      confirmDelete = false;
      message = "";
      this.init();
   }

   // ---------------- Player ----------------

   private void drawPlayer(int x, int width) {
      ActionButton back = new ActionButton(Textures.ICON_CHEVRON_LEFT, "Clips", false, () -> {
         closePlayer();
         this.init();
      });
      this.draw(back.position(x - 12, this.contentY - 4));
      int titleX = x + back.width - 4;
      Clips.Clip clip = open;
      if (renaming) {
         ActionButton save = new ActionButton(Textures.ICON_CHECK, "Save", false, this::finishRename);
         int fieldWidth = Math.min(320, width - back.width - save.width - 16);
         TextInput name = new TextInput("Clip name", 64, fieldWidth, (t) -> renameText = t).text(renameText).onEnter(this::finishRename);
         name.focused = true;
         this.draw(name.position(titleX, this.contentY - 4));
         this.draw(save.position(titleX + fieldWidth + 8, this.contentY - 4));
      } else {
         String title = Fonts.ellipsize(clip.name(), Theme.FONT.value, 0.8F, width - back.width);
         this.draw((new Label(() -> title, 0.8F, () -> Theme.FONT.value, () -> Theme.FOREGROUND.value)).position(titleX, this.contentY + 6));
      }

      int buttonsHeight = 34;
      int top = this.contentY + 38;
      int[] size = VideoView.fit(width, this.contentY + this.contentHeight - top - buttonsHeight - 12);
      this.draw((new VideoView(player, size[0], size[1])).position(x + (width - size[0]) / 2, top));

      int y = top + size[1] + 12;
      int bx = x;
      ActionButton show = new ActionButton(Textures.ICON_FOLDER, "Show in folder", true, () -> Clips.showInFolder(open.file()));
      this.draw(show.position(bx, y));
      bx += show.width + 8;
      ActionButton external = new ActionButton(Textures.ICON_EXTERNAL, "Open in player", true, () -> {
         player.setPlaying(false);
         Clips.openExternally(open.file());
      });
      this.draw(external.position(bx, y));
      bx += external.width + 8;
      ActionButton rename = new ActionButton(Textures.ICON_PENCIL, "Rename", true, () -> {
         renaming = true;
         renameText = open.name();
         this.init();
      });
      this.draw(rename.position(bx, y));
      ActionButton delete = new ActionButton(Textures.ICON_TRASH, confirmDelete ? "Click again to delete" : "Delete", !confirmDelete, () -> {
         if (!confirmDelete) {
            confirmDelete = true;
            this.init();
            return;
         }
         Clips.Clip doomed = open;
         closePlayer();
         message = Clips.delete(doomed) ? "Deleted " + doomed.name() : "Couldn't delete " + doomed.name();
         this.init();
      });
      this.draw(delete.position(x + width - delete.width, y));
      String details = Clips.formatSize(clip.sizeBytes()) + "  ·  " + clip.file().getName();
      this.draw((new Label(() -> details, 0.55F, Theme::getBodyFont, Theme::getMutedFg)).position(x, this.contentY + this.contentHeight - 8));
   }

   private void finishRename() {
      File renamed = Clips.rename(open, renameText);
      if (renamed == null) {
         message = "Couldn't rename it (is that name taken?)";
         renaming = false;
         this.init();
         return;
      }
      boolean playing = player != null && player.playing();
      long at = player != null ? player.position() : 0L;
      closePlayer();
      Clips.refresh();
      for (Clips.Clip c : Clips.library()) {
         if (c.file().equals(renamed)) {
            open = c;
         }
      }
      if (open != null) {
         player = new ClipPlayer(open.file());
         player.seek(at);
         player.setPlaying(playing);
      }
      renaming = false;
      this.init();
   }

   private static void closePlayer() {
      if (player != null) {
         player.close();
      }
      player = null;
      open = null;
      renaming = false;
      confirmDelete = false;
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (player != null && !renaming) {
         switch (keyCode) {
            case 32 -> {
               player.togglePlay();
               return true;
            }
            case 262 -> {
               player.seek(player.position() + 5000L);
               return true;
            }
            case 263 -> {
               player.seek(player.position() - 5000L);
               return true;
            }
            default -> {
            }
         }
      }
      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   public void render(RenderScope scope, int mouseX, int mouseY, float delta, long elapsed) {
      // A clip saved or deleted elsewhere (or the status changing) shows up without reopening.
      if (player == null && section == Section.LIBRARY && libraryCount >= 0 && Clips.library().size() != libraryCount) {
         this.init();
      }
      super.render(scope, mouseX, mouseY, delta, elapsed);
   }

   public void onClose() {
      closePlayer();
      super.onClose();
   }

   /** Fresh state when the page is opened from elsewhere. */
   public static ClipsScreen open() {
      closePlayer();
      message = "";
      return new ClipsScreen();
   }

   /** The instant replay's state, with its on/off switch and Save clip. */
   private static class ReplayStatus extends Element {
      private final SwitchButton toggle;
      private final ActionButton save;
      private final Runnable refresh;

      ReplayStatus(int width, Runnable refresh) {
         this.width = width;
         this.height = STATUS_HEIGHT;
         this.refresh = refresh;
         this.toggle = new SwitchButton("Recording", "Not recording", () -> ClipConfig.recording.value, () -> {
            Clips.setRecording(!ClipConfig.recording.value);
            refresh.run();
         });
         this.save = new ActionButton(Textures.ICON_CLIPS, "Save clip", false, ClipSaver::save);
      }

      public void render(RenderScope scope, ElementContext ctx) {
         scope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.PRIMARY.value, Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
         boolean on = ClipConfig.recording.value;
         boolean live = ReplayBuffer.active();
         String title;
         String detail;
         int dot;
         Ffmpeg.State ff = on ? Ffmpeg.state() : Ffmpeg.State.READY;
         if (on && ff == Ffmpeg.State.DOWNLOADING) {
            title = "Getting ready to record";
            detail = "Downloading the video encoder (one time)  ·  " + (int)(Ffmpeg.progress() * 100) + "%";
            dot = 0xFFFFC53D;
         } else if (on && ff == Ffmpeg.State.FAILED) {
            title = "Can't record";
            detail = Ffmpeg.error();
            dot = 0xFFFF6B6B;
         } else if (live) {
            title = ClipSaver.saving() ? "Saving clip..." : "Instant replay is on";
            detail = "Keeping the last " + ClipConfig.length.value + "s  ·  " + (int)ReplayBuffer.bufferedSeconds() + "s ready  ·  " + ReplayBuffer.session().outWidth + "×" + ReplayBuffer.session().outHeight + " " + ReplayBuffer.session().fps + " fps  ·  " + ReplayBuffer.session().encoder;
            dot = 0xFFFF3B3B;
         } else if (on) {
            title = "Starting...";
            detail = ReplayBuffer.lastError().isEmpty() ? "Join a world or open a menu to start recording" : ReplayBuffer.lastError();
            dot = 0xFFFFC53D;
         } else {
            title = "Instant replay is off";
            detail = "Nothing is being recorded. Turn it on to save clips of what just happened.";
            dot = Theme.withAlpha(0.35F, Theme.FOREGROUND.value);
         }
         if (!ClipSaver.status().isEmpty() && live) {
            detail = ClipSaver.status();
         }
         boolean blink = live && (System.currentTimeMillis() / 600L) % 2L == 0L;
         scope.drawRoundedRectangle(16, (this.height - 10) / 2, 10, 10, 5, live && !blink ? Theme.withAlpha(0.5F, dot) : dot);
         int right = this.toggle.width + 10 + (live ? this.save.width + 8 : 0) + 8;
         int textWidth = this.width - 36 - right;
         int font = Theme.FONT.value;
         scope.drawText(0.68F, Fonts.ellipsize(title, font, 0.68F, textWidth), 36, 10, font, Theme.FOREGROUND.value);
         scope.drawText(0.52F, Fonts.ellipsize(detail, Theme.getBodyFont(), 0.52F, textWidth), 36, 28, Theme.getBodyFont(), Theme.getMutedFg());
         if (on && ff == Ffmpeg.State.DOWNLOADING) {
            scope.drawProgressBar(36, this.height - 6, textWidth, 3, 1, Theme.withAlpha(0.12F, Theme.FOREGROUND.value), Theme.ACCENT.value, Ffmpeg.progress());
         }
         this.place(scope, ctx, this.toggle, this.width - 8 - this.toggle.width);
         if (live) {
            this.place(scope, ctx, this.save, this.width - 8 - this.toggle.width - 8 - this.save.width);
         }
      }

      private void place(RenderScope scope, ElementContext ctx, Element child, int x) {
         child.x = x;
         child.y = (this.height - child.height) / 2;
         scope.getMatrixStack().push();
         scope.getMatrixStack().translate((float)child.x, (float)child.y);
         child.render(scope, new ElementContext(ctx.elapsed, ctx.mouseX, ctx.mouseY, ctx.childFrame(), child));
         scope.getMatrixStack().pop();
      }

      public void click(int mouseX, int mouseY) {
         for (Element child : new Element[]{this.toggle, this.save}) {
            if (child == this.save && !ReplayBuffer.active()) {
               continue;
            }
            if (mouseX >= child.x && mouseX <= child.x + child.width && mouseY >= child.y && mouseY <= child.y + child.height) {
               child.click(mouseX - child.x, mouseY - child.y);
               return;
            }
         }
      }
   }

   /** "Find best settings": tests this PC and sets the recording options to suit it. */
   private static class TunerCard extends Element {
      private final ActionButton button = new ActionButton(Textures.ICON_SLIDERS, "Find best settings", false, ClipTuner::start);

      TunerCard(int width) {
         this.width = width;
         this.height = STATUS_HEIGHT;
      }

      public void render(RenderScope scope, ElementContext ctx) {
         scope.drawRoundedRectangle(0, 0, this.width, this.height, Theme.WIDGET_RADIUS.value, 1, Theme.PRIMARY.value, Theme.withAlpha(0.06F, Theme.FOREGROUND.value));
         boolean busy = ClipTuner.running();
         String title = busy ? "Testing your PC..." : "Best settings for your PC";
         String detail = ClipTuner.status().isEmpty() ? "Tests your graphics card and the game's speed, then picks the clearest settings that record smoothly" : ClipTuner.status();
         int right = busy ? 16 : this.button.width + 16;
         int textWidth = this.width - 16 - right;
         int font = Theme.FONT.value;
         scope.drawTexture(Textures.ICON_SLIDERS, 14, (this.height - 14) / 2, 0.0F, 0.0F, 14, 14, Theme.ACCENT.value);
         scope.drawText(0.68F, Fonts.ellipsize(title, font, 0.68F, textWidth - 20), 36, 10, font, Theme.FOREGROUND.value);
         scope.drawText(0.52F, Fonts.ellipsize(detail, Theme.getBodyFont(), 0.52F, textWidth - 20), 36, 28, Theme.getBodyFont(), Theme.getMutedFg());
         if (busy) {
            scope.drawProgressBar(36, this.height - 6, this.width - 52, 3, 1, Theme.withAlpha(0.12F, Theme.FOREGROUND.value), Theme.ACCENT.value, ClipTuner.progress());
         } else {
            this.button.x = this.width - 8 - this.button.width;
            this.button.y = (this.height - this.button.height) / 2;
            scope.getMatrixStack().push();
            scope.getMatrixStack().translate((float)this.button.x, (float)this.button.y);
            this.button.render(scope, new ElementContext(ctx.elapsed, ctx.mouseX, ctx.mouseY, ctx.childFrame(), this.button));
            scope.getMatrixStack().pop();
         }
      }

      public void click(int mouseX, int mouseY) {
         Element b = this.button;
         if (!ClipTuner.running() && mouseX >= b.x && mouseX <= b.x + b.width && mouseY >= b.y && mouseY <= b.y + b.height) {
            b.click(mouseX - b.x, mouseY - b.y);
         }
      }
   }

   private enum Section {
      LIBRARY("Library", "Your saved clips. Click one to watch it.", Textures.ICON_CLIPS),
      SETTINGS("Recording", "Length, quality, frame rate, audio and keys", Textures.ICON_SLIDERS);

      final String title;
      final String description;
      final IdentifierRef icon;

      Section(String title, String description, IdentifierRef icon) {
         this.title = title;
         this.description = description;
         this.icon = icon;
      }
   }
}
