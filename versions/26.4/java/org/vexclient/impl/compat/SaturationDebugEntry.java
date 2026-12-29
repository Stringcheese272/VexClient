package org.vexclient.impl.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.vexclient.mod.mods.SaturationMod;

/** Saturation's food stats line on the F3 screen, for Minecraft 26.4 (registered by DebugEntriesInvoker). */
public final class SaturationDebugEntry implements DebugScreenEntry {
   private static final DebugGroup GROUP = DebugGroup.Builder.titleless().build();

   @Override
   public void display(DebugScreenDisplayer lines, @Nullable Level level, @Nullable LevelChunk clientChunk, @Nullable LevelChunk chunk) {
      if (level != null) {
         String line = SaturationMod.debugLine(Minecraft.getInstance().player);
         if (line != null) {
            lines.addToGroup(GROUP, line);
         }
      }
   }
}
