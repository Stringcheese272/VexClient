package org.vexclient.mod;

import org.vexclient.mod.mods.ActionBarMod;
import org.vexclient.mod.mods.PlaytimeMod;
import org.vexclient.mod.mods.StopwatchMod;
import org.vexclient.mod.mods.ItemCounterMod;
import org.vexclient.mod.mods.PvpInfoMod;
import org.vexclient.mod.mods.ToggleSneakMod;
import org.vexclient.mod.mods.FovChangerMod;
import org.vexclient.mod.mods.HurtCamMod;
import org.vexclient.mod.mods.SnaplookMod;
import org.vexclient.mod.mods.InventoryHudMod;
import org.vexclient.mod.mods.CooldownsMod;
import org.vexclient.mod.mods.ShinyPotsMod;
import org.vexclient.mod.mods.ChatMod;
import org.vexclient.mod.mods.ScrollableTooltipsMod;
import org.vexclient.mod.mods.ItemSizeMod;
import org.vexclient.mod.mods.DamageTintMod;
import org.vexclient.mod.mods.ClearGlassMod;
import org.vexclient.mod.mods.FogCustomizerMod;
import org.vexclient.mod.mods.ClearWaterMod;
import org.vexclient.mod.mods.ChunkBordersMod;
import org.vexclient.mod.mods.LightOverlayMod;
import org.vexclient.mod.mods.HeightOverlayMod;
import org.vexclient.mod.mods.ParticlesMod;
import org.vexclient.mod.mods.WaypointsMod;
import org.vexclient.mod.mods.StretchResMod;
import org.vexclient.mod.mods.ArmorDisplayMod;
import org.vexclient.mod.mods.BossBarMod;
import org.vexclient.mod.mods.ClockMod;
import org.vexclient.mod.mods.ComboMod;
import org.vexclient.mod.mods.CompassMod;
import org.vexclient.mod.mods.CoordinatesMod;
import org.vexclient.mod.mods.CpsMod;
import org.vexclient.mod.mods.CrosshairMod;
import org.vexclient.mod.mods.DayCounterMod;
import org.vexclient.mod.mods.FpsMod;
import org.vexclient.mod.mods.FreelookMod;
import org.vexclient.mod.mods.FullbrightMod;
import org.vexclient.mod.mods.HealthDisplayMod;
import org.vexclient.mod.mods.HidePlantsMod;
import org.vexclient.mod.mods.HitColorMod;
import org.vexclient.mod.mods.HitboxesMod;
import org.vexclient.mod.mods.SwingSpeedMod;
import org.vexclient.mod.mods.TntTimerMod;
import org.vexclient.mod.mods.HotbarMod;
import org.vexclient.mod.mods.IconMod;
import org.vexclient.mod.mods.ItemPhysicsMod;
import org.vexclient.mod.mods.KeystrokesMod;
import org.vexclient.mod.mods.MemoryMod;
import org.vexclient.mod.mods.NametagsMod;
import org.vexclient.mod.mods.NoFogMod;
import org.vexclient.mod.mods.MotionBlurMod;
import org.vexclient.mod.mods.GlintColorMod;
import org.vexclient.mod.mods.SpotifyMod;
import org.vexclient.mod.mods.TitleMod;
import org.vexclient.mod.mods.BlockHighlightMod;
import org.vexclient.mod.mods.SkysMod;
import org.vexclient.mod.mods.NoParticlesMod;
import org.vexclient.mod.mods.PackDisplayMod;
import org.vexclient.mod.mods.PingMod;
import org.vexclient.mod.mods.PlayerCountMod;
import org.vexclient.mod.mods.PotionCounterMod;
import org.vexclient.mod.mods.CrystalOptimizerMod;
import org.vexclient.mod.mods.PvpVisualsMod;
import org.vexclient.mod.mods.RagdollMod;
import org.vexclient.mod.mods.CrossbowTweaksMod;
import org.vexclient.mod.mods.TotemCounterMod;
import org.vexclient.mod.mods.TotemPopsMod;
import org.vexclient.mod.mods.ReachMod;
import org.vexclient.mod.mods.ScoreboardMod;
import org.vexclient.mod.mods.ServerInfoMod;
import org.vexclient.mod.mods.SpeedometerMod;
import org.vexclient.mod.mods.StatusEffectsMod;
import org.vexclient.mod.mods.TpsMod;
import org.vexclient.mod.mods.ZoomMod;
import org.vexclient.mod.mods.NoArmorMod;
import org.vexclient.mod.mods.DropConfirmMod;
import org.vexclient.mod.mods.InventoryResizeMod;
import org.vexclient.mod.mods.LyricsMod;
import org.vexclient.mod.mods.TimeChangerMod;
import org.vexclient.mod.mods.WeatherChangerMod;
import org.vexclient.mod.mods.SaturationMod;

import java.util.ArrayList;
import java.util.List;

public class ModManager {
   public static List<Mod> ENABLED_MODS = new ArrayList();
   public static List<Mod> MODS = new ArrayList(List.of(new FpsMod(), new PingMod(), new CpsMod(), new ArmorDisplayMod(), new StatusEffectsMod(), new PotionCounterMod(), new TotemCounterMod(), new TotemPopsMod(), new KeystrokesMod(), new ServerInfoMod(), new IconMod(), new SpeedometerMod(), new ScoreboardMod(), new CoordinatesMod(), new ActionBarMod(), new BossBarMod(), new PackDisplayMod(), new ClockMod(), new HotbarMod(), new MemoryMod(), new PlayerCountMod(), new CompassMod(), new TpsMod(), new ComboMod(), new ReachMod(), new HealthDisplayMod(), new DayCounterMod(), new NoFogMod(), new NoParticlesMod(), new CrosshairMod(), new NametagsMod(), new ItemPhysicsMod(), new HidePlantsMod(), new NoArmorMod(), new SwingSpeedMod(), new HitColorMod(), new ZoomMod(), new FreelookMod(), new FullbrightMod(), new TntTimerMod(), new HitboxesMod(), new MotionBlurMod(), new GlintColorMod(), new SpotifyMod(), new TitleMod(), new BlockHighlightMod(), new SkysMod(), new PvpVisualsMod(), new RagdollMod(), new CrossbowTweaksMod(), new CrystalOptimizerMod(), new DropConfirmMod(), new InventoryResizeMod(), new SaturationMod(), new LyricsMod(), new WeatherChangerMod(), new TimeChangerMod(), new PlaytimeMod(), new StopwatchMod(), new ItemCounterMod(), new PvpInfoMod(), new ToggleSneakMod(), new FovChangerMod(), new HurtCamMod(), new SnaplookMod(), new InventoryHudMod(), new CooldownsMod(), new ShinyPotsMod(), new ChatMod(), new ScrollableTooltipsMod(), new ItemSizeMod(), new DamageTintMod(), new ClearGlassMod(), new FogCustomizerMod(), new ClearWaterMod(), new ChunkBordersMod(), new LightOverlayMod(), new HeightOverlayMod(), new ParticlesMod(), new WaypointsMod(), new StretchResMod()));

   public static void init() {
      MODS.removeIf((mod) -> !mod.isSupported());
      HudFirstUse.init(MODS);
      updateEnabledModules();
   }

   public static synchronized void updateEnabledModules() {
      ENABLED_MODS.clear();

      for(Mod m : MODS) {
         if (m.isEnabled()) {
            ENABLED_MODS.add(m);
         }
      }

   }
}
