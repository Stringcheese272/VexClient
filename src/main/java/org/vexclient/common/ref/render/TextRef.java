package org.vexclient.common.ref.render;

import org.vexclient.common.provider.Providers;
import org.vexclient.common.ref.asset.IdentifierRef;

public interface TextRef {
   TextRef withFont(IdentifierRef var1);

   int getWidth();

   static TextRef literal(String text) {
      return Providers.refConstructor.text(text);
   }
}
