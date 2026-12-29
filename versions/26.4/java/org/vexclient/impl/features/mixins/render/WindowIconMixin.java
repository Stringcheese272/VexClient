package org.vexclient.impl.features.mixins.render;

import com.mojang.blaze3d.platform.Window;
import java.io.InputStream;
import java.util.List;
import net.minecraft.server.packs.resources.IoSupplier;
import org.vexclient.impl.ui.WindowIcon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Uses the Vex icon for the game window instead of Minecraft's (Minecraft skips this on macOS). */
@Mixin(Window.class)
public abstract class WindowIconMixin {
   @ModifyArg(
      method = "setIcon(Lnet/minecraft/server/packs/PackMetadataResources;Lcom/mojang/blaze3d/platform/IconSet;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setIcon(Ljava/util/List;)V")
   )
   private List<IoSupplier<InputStream>> vex$vexIcon(List<IoSupplier<InputStream>> icons) {
      List<IoSupplier<InputStream>> vex = WindowIcon.icons();
      return vex != null ? vex : icons;
   }
}
