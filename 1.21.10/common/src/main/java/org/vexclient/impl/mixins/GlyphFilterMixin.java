package org.vexclient.impl.mixins;

import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;

/** Not needed before 1.21.11: Vex's font textures are made smooth when they're created (FontTextureMixin). */
@Mixin(FontTexture.class)
public class GlyphFilterMixin {
}
