package org.vexclient.common.ref.game;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.asset.SpriteRef;

public interface EffectRef {
   boolean shouldShowIcon();

   SpriteRef getIcon();

   default IdentifierRef getIconId() {
      return null;
   }

   boolean isInfinite();

   String getInfiniteText();

   int getDurationSeconds();
}
