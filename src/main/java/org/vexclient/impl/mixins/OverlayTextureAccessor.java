package org.vexclient.impl.mixins;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives Hit Color access to the texture that holds the red "damaged" tint. */
@Mixin(OverlayTexture.class)
public interface OverlayTextureAccessor {
   @Accessor("texture")
   DynamicTexture vex$getTexture();
}
