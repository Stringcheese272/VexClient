package org.vexclient.impl.features.ragdoll;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;

/** Added to ModelPart: its child parts by name, and its cubes. */
public interface ModelPartChildren {
   Map<String, ModelPart> vex$children();

   List<ModelPart.Cube> vex$cubes();
}
