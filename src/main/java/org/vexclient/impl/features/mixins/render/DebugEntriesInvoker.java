package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Saturation: adds its food stats entry to the F3 screen's list. */
@Mixin(DebugScreenEntries.class)
public interface DebugEntriesInvoker {
   @Invoker("register")
   static Identifier vex$register(Identifier id, DebugScreenEntry entry) {
      throw new AssertionError();
   }
}
