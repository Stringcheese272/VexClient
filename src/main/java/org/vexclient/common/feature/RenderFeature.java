package org.vexclient.common.feature;

public interface RenderFeature {
   int getScaledWindowWidth();

   int getScaledWindowHeight();

   int getFps();

   boolean isFirstPerson();

   void setFirstPerson();

   void setThirdPersonBack();
}
