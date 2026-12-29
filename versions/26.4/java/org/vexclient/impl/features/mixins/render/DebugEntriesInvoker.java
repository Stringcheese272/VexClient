package org.vexclient.impl.features.mixins.render;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vexclient.impl.compat.SaturationDebugEntry;

/**
 * Saturation: adds its food stats entry to the F3 screen's list. Minecraft 26.4 keeps the entries in a
 * registry filled once at startup, so it goes in there.
 */
@Mixin(DebugScreenEntries.class)
public abstract class DebugEntriesInvoker {
   @Inject(method = "bootstrap", at = @At("TAIL"))
   private static void vex$addFoodStats(WritableRegistry<DebugScreenEntry> registry, CallbackInfo ci) {
      Registry.register(registry, ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, Identifier.fromNamespaceAndPath("vexclient", "food_stats")), new SaturationDebugEntry());
   }
}
