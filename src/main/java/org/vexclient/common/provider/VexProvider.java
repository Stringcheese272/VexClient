package org.vexclient.common.provider;

import java.awt.image.BufferedImage;
import java.util.UUID;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.game.MinecraftClientRef;

public interface VexProvider {
   MinecraftClientRef getClient();

   void playClickSound();

   void logInfo(String var1);

   void logError(String var1);

   void logError(String var1, Throwable var2);

   void registerBufferedImageTexture(IdentifierRef var1, BufferedImage var2);

   void releaseTexture(IdentifierRef var1);

   String getModVersion();

   IdentifierRef getPlayerSkin();

   void showWarning(String var1, String var2);
}
