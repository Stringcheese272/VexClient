package org.vexclient.impl.features.mixins.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.resources.Identifier;
import org.vexclient.mod.mods.HitboxesMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hitboxes "Always show": treat F3+B as on while building the list of debug renderers. */
@Mixin(DebugRenderer.class)
public abstract class HitboxesToggleMixin {
   @WrapOperation(
      method = "refreshRendererList",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z")
   )
   private boolean vex$forceHitboxes(DebugScreenEntryList entries, Identifier entry, Operation<Boolean> original) {
      if (entry.equals(DebugScreenEntries.ENTITY_HITBOXES) && HitboxesMod.forceShow()) {
         return true;
      }
      return original.call(entries, entry);
   }
}
