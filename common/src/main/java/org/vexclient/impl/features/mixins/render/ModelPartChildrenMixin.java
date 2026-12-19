package org.vexclient.impl.features.mixins.render;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.vexclient.impl.features.ragdoll.ModelPartChildren;

/** Ragdoll: gives access to a model part's children and cubes, to build and move its boxes. */
@Mixin(ModelPart.class)
public abstract class ModelPartChildrenMixin implements ModelPartChildren {
   @Shadow
   @Final
   private Map<String, ModelPart> children;

   @Shadow
   @Final
   private List<ModelPart.Cube> cubes;

   public Map<String, ModelPart> vex$children() {
      return this.children;
   }

   public List<ModelPart.Cube> vex$cubes() {
      return this.cubes;
   }
}
