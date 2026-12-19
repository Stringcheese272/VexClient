package org.vexclient.common.ref.game;

import java.io.File;
import java.io.InputStream;
import java.util.UUID;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.render.WindowRef;
import org.vexclient.ui.VexScreen;

public interface MinecraftClientRef {
   File getRunDirectory();

   InputStream getResource(IdentifierRef var1);

   WindowRef getWindow();

   void setScreen(VexScreen var1);

   void setScreen(MinecraftScreen var1);

   String getAccessToken();

   UUID getUuid();

   String getUsername();

   void onClientStopping(Runnable var1);

   void scheduleStop();

   void executeOnThread(Runnable var1);

   String getPlayerListEntry(UUID var1);

   UUID getPlayerListEntryUUID(String var1);

   public static enum MinecraftScreen {
      SelectWorld,
      Multiplayer,
      Options,
      ModMenu;
   }
}
