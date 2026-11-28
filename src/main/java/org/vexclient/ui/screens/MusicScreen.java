package org.vexclient.ui.screens;

import org.vexclient.ui.PanelScreen;
import org.vexclient.ui.components.MediaPlayerCard;
import org.vexclient.ui.components.Sidebar;

/** The Music page in the sidebar: the player fills the whole panel. */
public class MusicScreen extends PanelScreen {
   public MusicScreen() {
      super("Music", Sidebar.MUSIC);
   }

   protected void panel() {
      this.draw((new MediaPlayerCard(this.contentWidth, this.contentHeight)).position(this.contentX, this.contentY));
   }
}
