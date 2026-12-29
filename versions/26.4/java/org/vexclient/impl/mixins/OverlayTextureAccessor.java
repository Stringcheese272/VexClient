package org.vexclient.impl.mixins;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets Hit Color swap in its own copy of the texture that holds the red "damaged" tint. Minecraft 26.4
 * frees its copy right after making it, so it can't be repainted in place.
 */
@Mixin(OverlayTexture.class)
public interface OverlayTextureAccessor {
   @Mutable
   @Accessor("textureView")
   void vex$setTextureView(GpuTextureView view);
}
