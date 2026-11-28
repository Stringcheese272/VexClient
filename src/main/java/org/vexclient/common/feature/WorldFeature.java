package org.vexclient.common.feature;

public interface WorldFeature {
   boolean hasWorld();

   long getWorldAge();

   default long getDay() {
      return this.getWorldAge() / 24000L;
   }
}
