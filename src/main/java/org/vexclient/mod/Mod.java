package org.vexclient.mod;

import java.util.function.Supplier;
import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.config.ConfigManager;
import org.vexclient.config.property.NamedProperty;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Textures;

public abstract class Mod {
   private final ModSpec spec;
   private final ConfigManager configManager;

   public Mod(ModSpec spec, NamedProperty... props) {
      this.spec = spec;
      this.configManager = new ConfigManager(spec.name);

      for(NamedProperty prop : props) {
         this.configManager.property(prop.name, prop.prop);
      }

   }

   public void render(RenderScope scope) {
   }

   public void tick() {
   }

   public abstract boolean isEnabled();

   public final void setEnabled(boolean e) {
      if (e && !this.isEnabled()) {
         HudFirstUse.onEnabled(this);
      }
      this.onEnabled(e);
      ModManager.updateEnabledModules();
   }

   public abstract void onEnabled(boolean var1);

   /** Stable id used for icons and saved state. */
   public final String getId() {
      return this.spec.namespace;
   }

   public final String getName() {
      return this.spec.name;
   }

   public IdentifierRef getIconTexture() {
      return Textures.getModIcon(this.spec.namespace);
   }

   public ConfigManager getConfig() {
      return this.configManager;
   }

   public String getDescription() {
      return this.spec.description;
   }

   public String[] getTags() {
      return this.spec.tags;
   }

   public String getVersion() {
      return this.spec.version;
   }

   public boolean isSupported() {
      for(Supplier<?> supplier : this.spec.requiresFeature) {
         if (supplier.get() == null) {
            return false;
         }
      }

      return true;
   }
}
