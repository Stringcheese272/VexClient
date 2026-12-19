package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** More hit particles: critical-hit and sharpness sparks on every hit, as many times over as you like. */
public class ParticlesMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty alwaysCrits = Property.bool(true);
   private static final BoolProperty alwaysSharpness = Property.bool(false);
   private static final IntProperty multiplier = Property.integer(2).range(1, 10);

   public ParticlesMod() {
      super((new ModSpec("Particles", "hitparticles")).description("Show critical and sharpness particles on every hit, multiplied").version("v0.1.0").tags("Visuals"),
         enabled.named("Enabled"),
         alwaysCrits.named("Always crits").description("Critical-hit stars on every hit"),
         alwaysSharpness.named("Always sharpness").description("Blue sharpness sparks on every hit"),
         multiplier.named("Multiplier").description("How many times over to show them"));
   }

   /** You hit something: add the particles. */
   public static void onHit(Entity target) {
      if (!enabled.value || target == null) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      for (int i = 0; i < multiplier.value; ++i) {
         if (alwaysCrits.value) {
            mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
         }
         if (alwaysSharpness.value) {
            mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
         }
      }
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
