package org.vexclient.impl.provider;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.vexclient.common.provider.RefConstructorProvider;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.render.TextRef;

public class RefConstructorImpl implements RefConstructorProvider {
   public IdentifierRef identifier(String fullPath) {
      return (IdentifierRef)(Object)Identifier.parse(fullPath);
   }

   public IdentifierRef identifier(String namespace, String path) {
      return (IdentifierRef)(Object)Identifier.fromNamespaceAndPath(namespace, path);
   }

   public TextRef text(String text) {
      return (TextRef)(Object)Component.literal(text);
   }
}
