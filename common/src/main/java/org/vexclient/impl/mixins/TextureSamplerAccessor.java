package org.vexclient.impl.mixins;

import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets compat.Tex change how a texture is sampled (1.21.11 keeps this on the texture as a sampler). */
@Mixin(AbstractTexture.class)
public interface TextureSamplerAccessor {
   @Accessor("sampler")
   void vex$setSampler(GpuSampler sampler);
}
