package org.vexclient.impl.mixins;

import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;

/** Not needed before 1.21.11 (compat.Tex sets sampling on the texture itself); kept so the mixin list matches. */
@Mixin(AbstractTexture.class)
public interface TextureSamplerAccessor {
}
