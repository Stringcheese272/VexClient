package org.vexclient.mod.mods;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.Property;
import org.vexclient.impl.features.mixins.entity.FoodDataAccessor;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/**
 * Saturation: the AppleSkin overlays. Saturation drawn over the hunger bar, a flashing preview of what
 * the food in your hand restores (hunger, saturation and health), the exhaustion bar behind the hunger
 * bar, food values in tooltips, and food stats on F3. Ported from AppleSkin by squeek502 (public domain),
 * with colors you can change.
 */
public class SaturationMod extends Mod {
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty overlay = Property.bool(true);
   private static final ColorProperty saturationColor = Property.color(0xFFFFFFFF);
   private static final BoolProperty preview = Property.bool(true);
   private static final BoolProperty offhand = Property.bool(true);
   private static final BoolProperty healthPreview = Property.bool(true);
   private static final ColorProperty previewColor = Property.color(0xFFFFFFFF);
   private static final FloatProperty flashAlpha = Property.floatProp(0.65F).range(0.1F, 1.0F, 0.05F);
   private static final BoolProperty exhaustion = Property.bool(true);
   private static final ColorProperty exhaustionColor = Property.color(0xBFFFFFFF);
   private static final BoolProperty shake = Property.bool(true);
   private static final BoolProperty tooltip = Property.bool(true);
   private static final BoolProperty tooltipShift = Property.bool(false);
   private static final BoolProperty debug = Property.bool(true);
   private static final BoolProperty number = Property.bool(false);

   public static final float MAX_EXHAUSTION = 4.0F;
   private static final float REGEN_EXHAUSTION_INCREMENT = 6.0F;

   private static final Identifier ICONS = Identifier.fromNamespaceAndPath("vexclient", "textures/gui/saturation_icons.png");
   private static final Identifier ICONS_TINT = Identifier.fromNamespaceAndPath("vexclient", "textures/gui/saturation_icons_tint.png");
   private static final Identifier HUNGER_OUTLINE = Identifier.fromNamespaceAndPath("vexclient", "saturation/tooltip_hunger_outline");
   private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
   private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
   private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
   private static final Identifier FOOD_EMPTY_HUNGER = Identifier.withDefaultNamespace("hud/food_empty_hunger");
   private static final Identifier FOOD_HALF_HUNGER = Identifier.withDefaultNamespace("hud/food_half_hunger");
   private static final Identifier FOOD_FULL_HUNGER = Identifier.withDefaultNamespace("hud/food_full_hunger");
   private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
   private static final Identifier HEART_HARDCORE_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container_hardcore");
   private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
   private static final Identifier HEART_HARDCORE_FULL = Identifier.withDefaultNamespace("hud/heart/hardcore_full");
   private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
   private static final Identifier HEART_HARDCORE_HALF = Identifier.withDefaultNamespace("hud/heart/hardcore_half");

   /** Drawing calls; each Minecraft version hands in its own GUI graphics. */
   public interface Gfx {
      /** A GUI sprite, w x h. */
      void sprite(Identifier sprite, int x, int y, int w, int h, int argb);

      /** Part of a 256 x 256 texture. */
      void blit(Identifier texture, int x, int y, int u, int v, int w, int h, int argb);

      /** Shadowed text, drawn at (dx, dy) after moving to (x, y) and scaling. */
      void text(String text, int x, int y, float scale, int dx, int dy, int argb);
   }

   /** Exhaustion and natural regeneration sent by servers running AppleSkin. */
   public static boolean naturalRegeneration = true;

   private static float unclampedFlash;
   private static float flash;
   private static int flashDir = 1;

   private static final Random RANDOM = new Random();
   private static final int[] FOOD_DY = new int[10];
   private static int[] heartDx = new int[0];
   private static int[] heartDy = new int[0];
   private static int offsetsTick = Integer.MIN_VALUE;

   public SaturationMod() {
      super((new ModSpec("Saturation", "saturation")).description("AppleSkin: saturation, food previews, exhaustion and food tooltips, in your colors").version("v0.2.0").tags("Utility"),
         enabled.named("Enabled"),
         overlay.named("Saturation overlay").description("Show your saturation over the hunger bar"),
         saturationColor.named("Saturation color").description("Color of the saturation icons; white keeps AppleSkin's gold"),
         preview.named("Food preview").description("Flash the hunger and saturation the food you're holding would restore"),
         offhand.named("Offhand food").description("Also preview food held in your offhand"),
         healthPreview.named("Health preview").description("Flash the health that eating the food you're holding would regenerate"),
         previewColor.named("Preview color").description("Tint of the flashing previews; white keeps the icons' own colors"),
         flashAlpha.named("Flash strength").description("How visible the flashing previews get at their brightest"),
         exhaustion.named("Exhaustion bar").description("Show how close you are to losing saturation or hunger, behind the hunger bar"),
         exhaustionColor.named("Exhaustion color").description("Color of the exhaustion bar"),
         shake.named("Shake with hunger bar").description("Move the icons with the hunger bar when it shakes"),
         tooltip.named("Food tooltips").description("Show hunger and saturation icons in food tooltips"),
         tooltipShift.named("Tooltips only with Shift").description("Only show food values in tooltips while Shift is held"),
         debug.named("F3 food stats").description("Show hunger, saturation and exhaustion on the F3 screen"),
         number.named("Saturation number").description("Also show your saturation as a number beside the hunger bar"));
   }

   private static boolean on() {
      return enabled.value;
   }

   private static int withAlpha(int argb, float alpha) {
      int a = Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, alpha)));
      return a << 24 | (argb & 0xFFFFFF);
   }

   private static int white(float alpha) {
      return withAlpha(0xFFFFFFFF, alpha);
   }

   // ---------------- flashing ----------------

   /** Every client tick: steps the flash of the previews. */
   public static void flashTick() {
      unclampedFlash += flashDir * 0.125F;
      if (unclampedFlash >= 1.5F) {
         flashDir = -1;
      } else if (unclampedFlash <= -0.5F) {
         flashDir = 1;
      }
      flash = Math.max(0.0F, Math.min(1.0F, unclampedFlash)) * Math.max(0.0F, Math.min(1.0F, flashAlpha.value));
   }

   private static void resetFlash() {
      unclampedFlash = flash = 0.0F;
      flashDir = 1;
   }

   // ---------------- food helpers ----------------

   /** Food in a stack: its food values and how it's eaten, or null. */
   public record Food(FoodProperties food, Consumable consumable, ItemStack stack) {
   }

   public static Food food(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return null;
      }
      FoodProperties food = stack.get(DataComponents.FOOD);
      Consumable consumable = stack.get(DataComponents.CONSUMABLE);
      return food == null || consumable == null ? null : new Food(food, consumable, stack);
   }

   private static boolean rotten(Consumable consumable) {
      for (ConsumeEffect effect : consumable.onConsumeEffects()) {
         if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
            for (MobEffectInstance inst : apply.effects()) {
               if (inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                  return true;
               }
            }
         }
      }
      return false;
   }

   private static Food heldFood(Player player) {
      Food held = food(player.getMainHandItem());
      boolean canEat = held != null && player.canEat(held.food().canAlwaysEat());
      if (offhand.value && !canEat) {
         held = food(player.getOffhandItem());
         canEat = held != null && player.canEat(held.food().canAlwaysEat());
      }
      return canEat ? held : null;
   }

   /** Exhaustion: the server's own value in singleplayer, otherwise what an AppleSkin server sent. */
   public static float exhaustion(Player player) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getSingleplayerServer() != null) {
         ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
         if (sp != null) {
            return ((FoodDataAccessor)sp.getFoodData()).vex$getExhaustion();
         }
      }
      return ((FoodDataAccessor)player.getFoodData()).vex$getExhaustion();
   }

   public static void setExhaustion(Player player, float value) {
      ((FoodDataAccessor)player.getFoodData()).vex$setExhaustion(value);
   }

   private static float estimatedHealth(Player player, Food food) {
      if (!(player.getHealth() > 0.0F && player.getHealth() < player.getMaxHealth())) {
         return 0.0F;
      }
      FoodData stats = player.getFoodData();
      int foodLevel = Math.min(stats.getFoodLevel() + food.food().nutrition(), 20);
      float health = 0.0F;
      if (foodLevel >= 18 && naturalRegeneration) {
         float saturation = Math.min(stats.getSaturationLevel() + food.food().saturation(), (float)foodLevel);
         health = estimatedHealth(foodLevel, saturation, exhaustion(player));
      }
      for (ConsumeEffect effect : food.consumable().onConsumeEffects()) {
         if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
            for (MobEffectInstance inst : apply.effects()) {
               if (inst.getEffect().equals(MobEffects.REGENERATION)) {
                  health += (float)Math.floor(inst.getDuration() / Math.max(50 >> inst.getAmplifier(), 1));
                  break;
               }
            }
         }
      }
      return health;
   }

   private static float estimatedHealth(int foodLevel, float saturation, float exhaustionLevel) {
      float health = 0.0F;
      if (!Float.isFinite(exhaustionLevel) || !Float.isFinite(saturation)) {
         return 0.0F;
      }
      while (foodLevel >= 18) {
         while (exhaustionLevel > MAX_EXHAUSTION) {
            exhaustionLevel -= MAX_EXHAUSTION;
            if (saturation > 0.0F) {
               saturation = Math.max(saturation - 1.0F, 0.0F);
            } else {
               foodLevel -= 1;
            }
         }
         if (foodLevel >= 20 && Float.compare(saturation, Float.MIN_NORMAL) > 0) {
            float limited = Math.min(saturation, REGEN_EXHAUSTION_INCREMENT);
            float untilAboveMax = Math.nextUp(MAX_EXHAUSTION) - exhaustionLevel;
            int steps = Math.max(1, (int)Math.ceil(untilAboveMax / limited));
            health += limited / REGEN_EXHAUSTION_INCREMENT * steps;
            exhaustionLevel += limited * steps;
         } else if (foodLevel >= 18) {
            health += 1.0F;
            exhaustionLevel += REGEN_EXHAUSTION_INCREMENT;
         }
      }
      return health;
   }

   // ---------------- shake offsets, matching the vanilla HUD's random ----------------

   private static void offsets(int guiTicks, Player player) {
      if (guiTicks == offsetsTick) {
         return;
      }
      offsetsTick = guiTicks;
      float absorption = (float)Math.ceil(player.getAbsorptionAmount());
      int hearts = (int)Math.ceil((player.getMaxHealth() + absorption) / 2.0F);
      if (hearts < 0 || hearts > 1000) {
         hearts = 0;
      }
      int rows = (int)Math.ceil(hearts / 10.0F);
      int rowHeight = Math.max(10 - (rows - 2), 3);
      boolean shakeHealth = false;
      boolean shakeFood = false;
      if (shake.value) {
         FoodData food = player.getFoodData();
         shakeFood = food.getSaturationLevel() <= 0.0F && guiTicks % (food.getFoodLevel() * 3 + 1) == 0;
         shakeHealth = Math.ceil(player.getHealth()) <= 4;
      }
      RANDOM.setSeed(guiTicks * 312871L);
      if (heartDx.length != hearts) {
         heartDx = new int[hearts];
         heartDy = new int[hearts];
      }
      for (int i = hearts - 1; i >= 0; --i) {
         int row = (int)Math.ceil((i + 1) / 10.0F) - 1;
         heartDx[i] = i % 10 * 8;
         heartDy[i] = -(row * rowHeight) + (shakeHealth ? RANDOM.nextInt(2) : 0);
      }
      for (int i = 0; i < 10; ++i) {
         FOOD_DY[i] = shakeFood ? RANDOM.nextInt(3) - 1 : 0;
      }
   }

   // ---------------- HUD ----------------

   /** Before the hunger bar: the exhaustion bar behind it. */
   public static void preFood(Player player, int top, int right, Gfx g) {
      if (!on() || !exhaustion.value || player == null) {
         return;
      }
      float ratio = Math.min(1.0F, Math.max(0.0F, exhaustion(player) / MAX_EXHAUSTION));
      int width = (int)(ratio * 81.0F);
      g.blit(ICONS, right - width, top, 81 - width, 18, width, 9, exhaustionColor.value);
   }

   /** After the hunger bar: saturation, and the preview of the food in your hand. */
   public static void postFood(Player player, int top, int right, int guiTicks, Gfx g) {
      if (!on() || player == null) {
         return;
      }
      offsets(guiTicks, player);
      FoodData stats = player.getFoodData();
      if (number.value) {
         g.text(String.format(Locale.ROOT, "%.1f", stats.getSaturationLevel()), right + 2, top + 1, 1.0F, 0, 0, satColor(1.0F));
      }
      if (overlay.value) {
         drawSaturation(stats.getSaturationLevel(), 0.0F, right, top, 1.0F, g);
      }
      Food held = heldFood(player);
      if (held == null) {
         resetFlash();
         return;
      }
      if (preview.value) {
         int hunger = held.food().nutrition();
         float satIncrement = held.food().saturation();
         drawHunger(hunger, stats.getFoodLevel(), right, top, flash, rotten(held.consumable()), g);
         int newFood = stats.getFoodLevel() + hunger;
         float newSaturation = stats.getSaturationLevel() + satIncrement;
         if (overlay.value) {
            float gained = newSaturation > newFood ? newFood - stats.getSaturationLevel() : satIncrement;
            drawSaturation(stats.getSaturationLevel(), gained, right, top, flash, g);
         }
      }
   }

   /** After the hearts: the health the food in your hand would regenerate. */
   public static void postHearts(Player player, int left, int top, int guiTicks, Gfx g) {
      if (!on() || !healthPreview.value || player == null) {
         return;
      }
      Food held = heldFood(player);
      if (held == null) {
         resetFlash();
         return;
      }
      offsets(guiTicks, player);
      if (heartDx.length == 0 || player.level().getDifficulty() == Difficulty.PEACEFUL) {
         return;
      }
      FoodData stats = player.getFoodData();
      if (stats.getFoodLevel() >= 18 || player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.WITHER) || player.hasEffect(MobEffects.REGENERATION)) {
         return;
      }
      float health = player.getHealth();
      float modified = Math.min(health + estimatedHealth(player, held), player.getMaxHealth());
      if (modified <= health) {
         return;
      }
      boolean hardcore = player.level().getLevelData().isHardcore();
      int fixedModified = (int)Math.ceil(modified);
      int start = (int)Math.max(0.0, Math.ceil(health) / 2.0F);
      int end = (int)Math.max(0.0, Math.ceil(modified / 2.0F));
      for (int i = start; i < end; ++i) {
         int x = left + (i < heartDx.length ? heartDx[i] : 0);
         int y = top + (i < heartDy.length ? heartDy[i] : 0);
         g.sprite(hardcore ? HEART_HARDCORE_CONTAINER : HEART_CONTAINER, x, y, 9, 9, white(flash * 0.25F));
         boolean half = i * 2 + 1 == fixedModified;
         Identifier icon = hardcore ? (half ? HEART_HARDCORE_HALF : HEART_HARDCORE_FULL) : (half ? HEART_HALF : HEART_FULL);
         g.sprite(icon, x, y, 9, 9, previewTint(flash));
      }
   }

   private static boolean tinted() {
      return (saturationColor.value & 0xFFFFFF) != 0xFFFFFF;
   }

   private static int satColor(float alpha) {
      return withAlpha(saturationColor.value, alpha);
   }

   private static int previewTint(float alpha) {
      return withAlpha(previewColor.value, alpha);
   }

   private static void drawSaturation(float level, float gained, int right, int top, float alpha, Gfx g) {
      if (level + gained < 0.0F) {
         return;
      }
      float modified = Math.max(0.0F, Math.min(level + gained, 20.0F));
      int start = gained != 0.0F ? (int)Math.max(level / 2.0F, 0.0F) : 0;
      int end = (int)Math.ceil(modified / 2.0F);
      Identifier tex = tinted() ? ICONS_TINT : ICONS;
      int color = satColor(alpha);
      for (int i = start; i < end; ++i) {
         int x = right - i * 8 - 9;
         int y = top + FOOD_DY[Math.min(i, 9)];
         float bar = modified / 2.0F - i;
         int u = bar >= 1.0F ? 27 : bar > 0.5F ? 18 : bar > 0.25F ? 9 : 0;
         g.blit(tex, x, y, u, 0, 9, 9, color);
      }
   }

   private static void drawHunger(int restored, int foodLevel, int right, int top, float alpha, boolean rotten, Gfx g) {
      if (restored <= 0) {
         return;
      }
      int modified = Math.max(0, Math.min(20, foodLevel + restored));
      int start = Math.max(0, foodLevel / 2);
      int end = (int)Math.ceil(modified / 2.0F);
      for (int i = start; i < end; ++i) {
         int x = right - i * 8 - 9;
         int y = top + FOOD_DY[Math.min(i, 9)];
         g.sprite(rotten ? FOOD_EMPTY_HUNGER : FOOD_EMPTY, x, y, 9, 9, white(alpha * 0.25F));
         boolean half = i * 2 + 1 == modified;
         g.sprite(rotten ? (half ? FOOD_HALF_HUNGER : FOOD_FULL_HUNGER) : (half ? FOOD_HALF : FOOD_FULL), x, y, 9, 9, previewTint(alpha));
      }
   }

   // ---------------- tooltips ----------------

   /**
    * A tooltip line that stands for the food icons: each version's tooltip mixin swaps it for a
    * tooltip component that draws them.
    */
   public static final class FoodLine implements Component, FormattedCharSequence {
      private static final List<Component> NO_SIBLINGS = new ArrayList<>();
      public final Food food;
      private final int hungerBars;
      private final String hungerText;
      private final int saturationBars;
      private final String saturationText;

      FoodLine(Food food) {
         this.food = food;
         int hunger = food.food().nutrition();
         float saturation = food.food().saturation();
         int hb = (int)Math.ceil(Math.abs(hunger) / 2.0F);
         String ht = null;
         if (hb > 10) {
            ht = "x" + ((hunger < 0 ? -1 : 1) * hb);
            hb = 1;
         }
         int sb = (int)Math.ceil(Math.abs(saturation) / 2.0F);
         String st = null;
         if (sb > 10 || sb == 0) {
            st = "x" + ((saturation < 0.0F ? -1 : 1) * sb);
            sb = 1;
         }
         this.hungerBars = hb;
         this.hungerText = ht;
         this.saturationBars = sb;
         this.saturationText = st;
      }

      public Style getStyle() {
         return Style.EMPTY;
      }

      public ComponentContents getContents() {
         return PlainTextContents.EMPTY;
      }

      public List<Component> getSiblings() {
         return NO_SIBLINGS;
      }

      public FormattedCharSequence getVisualOrderText() {
         return this;
      }

      public boolean accept(FormattedCharSink sink) {
         return StringDecomposer.iterateFormatted(this, this.getStyle(), sink);
      }

      public int height() {
         return 9 + 1 + 7 + 3;
      }

      public int width(Font font) {
         int hunger = this.hungerBars * 9 + (this.hungerText != null ? font.width(this.hungerText) : 0);
         int saturation = this.saturationBars * 7 + (this.saturationText != null ? font.width(this.saturationText) : 0);
         return Math.max(hunger, saturation);
      }

      public void draw(int tipX, int tipY, Gfx g) {
         int hunger = this.food.food().nutrition();
         int x = tipX + (this.hungerBars - 1) * 9;
         int y = tipY;
         boolean rotten = rotten(this.food.consumable());
         for (int i = 0; i < this.hungerBars * 2; i += 2) {
            g.sprite(FOOD_EMPTY, x, y, 9, 9, 0xFFFFFFFF);
            // AppleSkin outlines only foods that take hunger away (no other mod changes food values here).
            if (hunger < 0) {
               g.sprite(HUNGER_OUTLINE, x, y, 9, 9, 0xFFFFFFFF);
            }
            boolean half = hunger - 1 == i;
            Identifier icon = rotten ? (half ? FOOD_HALF_HUNGER : FOOD_FULL_HUNGER) : (half ? FOOD_HALF : FOOD_FULL);
            g.sprite(icon, x, y, 9, 9, 0x40FFFFFF);
            if (hunger > i) {
               g.sprite(icon, x, y, 9, 9, 0xFFFFFFFF);
            }
            x -= 9;
         }
         if (this.hungerText != null) {
            x += 18;
            g.text(this.hungerText, x, y, 0.75F, 2, 2, 0xFFAAAAAA);
         }
         x = tipX + (this.saturationBars - 1) * 7;
         y += 10;
         float saturation = this.food.food().saturation();
         float abs = Math.abs(saturation);
         Identifier tex = tinted() ? ICONS_TINT : ICONS;
         for (int i = 0; i < this.saturationBars * 2; i += 2) {
            float bar = (abs - i) / 2.0F;
            boolean faded = abs <= i;
            int u = bar >= 1.0F ? 21 : bar > 0.5F ? 14 : bar > 0.25F ? 7 : bar > 0.0F ? 0 : 28;
            g.blit(saturation >= 0.0F ? tex : ICONS, x, y, u, saturation >= 0.0F ? 27 : 34, 7, 7, saturation >= 0.0F ? satColor(faded ? 0.5F : 1.0F) : white(faded ? 0.5F : 1.0F));
            x -= 7;
         }
         if (this.saturationText != null) {
            x += 14;
            g.text(this.saturationText, x, y, 0.75F, 2, 1, 0xFFAAAAAA);
         }
      }
   }

   /** Adds the food icons line to a food's tooltip. */
   public static void addTooltip(ItemStack stack, TooltipFlag flag, List<Component> lines) {
      if (!on() || !tooltip.value || stack == null || stack.isEmpty() || lines == null) {
         return;
      }
      if (!flag.isCreative() && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).hideTooltip()) {
         return;
      }
      if (tooltipShift.value && !Minecraft.getInstance().hasShiftDown()) {
         return;
      }
      Food food = food(stack);
      if (food == null) {
         return;
      }
      FoodLine line = new FoodLine(food);
      if (line.hungerBars > 0) {
         try {
            lines.add(line);
         } catch (UnsupportedOperationException ignored) {
            // The list can't be changed, e.g. the item hides its tooltip.
         }
      }
   }

   // ---------------- F3 ----------------

   /** The F3 line, or null when it's off. */
   public static String debugLine(Player player) {
      if (!on() || !debug.value || player == null) {
         return null;
      }
      FoodData stats = player.getFoodData();
      return "hunger: " + stats.getFoodLevel() + ", sat: " + new java.text.DecimalFormat("#.##").format(stats.getSaturationLevel())
         + ", exh: " + new java.text.DecimalFormat("0.00").format(exhaustion(player)) + "/" + new java.text.DecimalFormat("#.##").format(MAX_EXHAUSTION);
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
