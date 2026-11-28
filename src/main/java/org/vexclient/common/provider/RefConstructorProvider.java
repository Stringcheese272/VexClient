package org.vexclient.common.provider;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.render.TextRef;

public interface RefConstructorProvider {
   IdentifierRef identifier(String var1, String var2);

   IdentifierRef identifier(String var1);

   TextRef text(String var1);
}
