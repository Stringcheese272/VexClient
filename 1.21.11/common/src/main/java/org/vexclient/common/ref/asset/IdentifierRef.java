package org.vexclient.common.ref.asset;

import org.vexclient.common.provider.Providers;

public interface IdentifierRef {
   static IdentifierRef of(String namespace, String path) {
      return Providers.refConstructor.identifier(namespace, path);
   }

   static IdentifierRef of(String fullPath) {
      return Providers.refConstructor.identifier(fullPath);
   }

   static IdentifierRef ofVex(String path) {
      return of("vexclient", path);
   }

   static IdentifierRef ofVanilla(String path) {
      return of("minecraft", path);
   }

   String toString();
}
