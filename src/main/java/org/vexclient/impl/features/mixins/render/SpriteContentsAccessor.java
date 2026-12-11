package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sprite's pixels: as loaded (Low fire) and at each mip level (Clear Glass). */
@Mixin(SpriteContents.class)
public interface SpriteContentsAccessor {
   @Accessor("byMipLevel")
   NativeImage[] vex$mips();

   @Accessor("originalImage")
   NativeImage vex$original();
}
