package org.vexclient.impl.mixins;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.render.TextRef;
import org.vexclient.core.VexClient;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({Component.class})
public interface TextMixin extends TextRef {
   default TextRef withFont(IdentifierRef font) {
      return (TextRef)(Object)((Component)this).copy().setStyle(Style.EMPTY.withFont(new FontDescription.Resource((Identifier)(Object)font)));
   }

   default int getWidth() {
      return VexClient.client.font.width((Component)this);
   }
}
