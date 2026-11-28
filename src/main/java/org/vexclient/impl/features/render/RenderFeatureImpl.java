package org.vexclient.impl.features.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import org.vexclient.common.feature.RenderFeature;

public class RenderFeatureImpl implements RenderFeature {
   private final Minecraft mc;

   public RenderFeatureImpl(Minecraft mc) {
      this.mc = mc;
   }

   public int getScaledWindowWidth() {
      return this.mc.getWindow().getGuiScaledWidth();
   }

   public int getScaledWindowHeight() {
      return this.mc.getWindow().getGuiScaledHeight();
   }

   public int getFps() {
      return this.mc.getFps();
   }

   public boolean isFirstPerson() {
      return this.mc.options.getCameraType() == CameraType.FIRST_PERSON;
   }

   public void setFirstPerson() {
      this.mc.options.setCameraType(CameraType.FIRST_PERSON);
   }

   public void setThirdPersonBack() {
      this.mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
   }
}
