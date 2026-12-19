package org.vexclient.core.mixin;

import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({GuiGraphicsExtractor.class})
public interface DrawContextAccessor {
   @Accessor("guiRenderState")
   GuiRenderState getState();
}
