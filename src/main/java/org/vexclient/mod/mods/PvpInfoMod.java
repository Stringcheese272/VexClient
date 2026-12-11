package org.vexclient.mod.mods;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.core.VexClient;
import org.vexclient.impl.features.CombatTracker;
import org.vexclient.mod.HudMod;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModLayout;
import org.vexclient.mod.ModSpec;
import org.vexclient.ui.RenderScope;
import org.vexclient.ui.resources.Fonts;

/** The fight at a glance: who you're hitting, their health and distance, your combo and reach. */
public class PvpInfoMod extends Mod implements HudMod {
   /** How long after your last hit the target stays shown. */
   private static final long TARGET_TIMEOUT_MS = 8000L;
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty showHealth = Property.bool(true);
   private static final BoolProperty showDistance = Property.bool(true);
   private static final BoolProperty showCombo = Property.bool(true);
   private static final BoolProperty showReach = Property.bool(true);
   private static final BoolProperty hideOutOfFight = Property.bool(true);
   private static final ModLayout layout = new ModLayout(110, 50);

   public PvpInfoMod() {
      super((new ModSpec("PvP Info", "pvpinfo")).description("Shows your target's health and distance, your combo and reach").version("v0.1.0").tags("HUD"),
         enabled.named("Enabled"),
         showHealth.named("Target health").description("Your target's health, absorption included"),
         showDistance.named("Target distance").description("How far away your target is, in blocks"),
         showCombo.named("Combo").description("Hits in a row without being hit back"),
         showReach.named("Reach").description("How far your last hit landed from"),
         hideOutOfFight.named("Hide out of a fight").description("Only show while you're fighting someone"),
         layout.prop());
   }

   public void tick() {
      CombatTracker.tick();
   }

   public void renderHud(RenderScope scope) {
      LivingEntity target = CombatTracker.target(TARGET_TIMEOUT_MS);
      LocalPlayer player = VexClient.client.player;
      if (target == null && hideOutOfFight.value || player == null) {
         layout.width = 0;
         layout.height = 0;
         return;
      }
      String name = target == null ? "No target" : target.getName().getString();
      float health = target == null ? -1.0F : target.getHealth() + target.getAbsorptionAmount();
      double distance = target == null ? -1.0 : player.distanceTo(target);
      this.draw(scope, name, health, distance, CombatTracker.combo(), CombatTracker.reach());
   }

   public void renderDummy(RenderScope scope) {
      this.draw(scope, "Steve", 13.5F, 3.2, 4, 2.87);
   }

   private void draw(RenderScope scope, String name, float health, double distance, int combo, double reach) {
      List<String> lines = new ArrayList<>();
      lines.add(name);
      if (showHealth.value) {
         lines.add("Health: " + (health < 0.0F ? "-" : String.format("%.1f", health)));
      }
      if (showDistance.value) {
         lines.add("Distance: " + (distance < 0.0 ? "-" : String.format("%.1f", distance)));
      }
      if (showCombo.value) {
         lines.add("Combo: " + combo);
      }
      if (showReach.value) {
         lines.add("Reach: " + (reach < 0.0 ? "-" : String.format("%.2f", reach)));
      }
      int lineHeight = Fonts.getHeight() + 2;
      int width = 0;
      for (int i = 0; i < lines.size(); ++i) {
         String line = lines.get(i);
         scope.drawText(line, 0, i * lineHeight, layout.font.value, layout.fgColor.value);
         width = Math.max(width, Fonts.getWidth(line, layout.font.value));
      }
      layout.width = width;
      layout.height = lines.size() * lineHeight;
   }

   public ModLayout getDimensions() {
      return layout;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
