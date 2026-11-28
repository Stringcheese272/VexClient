package org.vexclient.mod.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** A custom crosshair: shape, size, color, and a different color when you can hit a player. */
public class CrosshairMod extends Mod {
   public static final BoolProperty enabled = Property.bool(false);
   private static final SelectProperty style = Property.select(0, "Vanilla", "Cross", "Dot", "Cross with dot");
   private static final int VANILLA = 0;
   private static final int CROSS = 1;
   private static final int DOT = 2;
   private static final FloatProperty scale = Property.floatProp(1.0F).range(0.5F, 4.0F, 0.1F).unit("×");
   private static final IntProperty size = Property.integer(5).range(1, 20);
   private static final IntProperty thickness = Property.integer(1).range(1, 5);
   private static final IntProperty gap = Property.integer(2).range(0, 10);
   private static final ColorProperty color = Property.color(-1);
   private static final BoolProperty outline = Property.bool(true);
   private static final BoolProperty invert = Property.bool(false);
   private static final BoolProperty attackHighlight = Property.bool(true);
   private static final SelectProperty attackTargets = Property.select(0, "Players", "Any mob");
   private static final BoolProperty onlyWhenCharged = Property.bool(false);
   private static final ColorProperty attackColor = Property.color(0xFFFF3B3B);
   private static final int OUTLINE_COLOR = 0xFF000000;

   public CrosshairMod() {
      super((new ModSpec("Crosshair", "crosshair")).description("Customize your crosshair").tags("Visuals").version("v0.3.0"),
         enabled.named("Enabled"),
         style.named("Style").description("Shape of the crosshair"),
         scale.named("Scale").description("Size of the whole crosshair, including the vanilla one"),
         size.named("Size").description("Length of each line"),
         thickness.named("Thickness").description("Width of the lines and dot"),
         gap.named("Gap").description("Space between the center and the lines"),
         color.named("Color").description("Normal crosshair color"),
         outline.named("Outline").description("Dark outline so it shows on bright backgrounds"),
         invert.named("Invert like vanilla").description("Vanilla style only: invert the colors behind it like Minecraft does, instead of using Color"),
         attackHighlight.named("Attack color").description("Change color when you're aiming at something you can hit"),
         attackTargets.named("Attack color on").description("Players only, or any mob"),
         onlyWhenCharged.named("Only when charged").description("Only change color once your attack is fully charged"),
         attackColor.named("Attack color").description("Crosshair color while you can hit the target"));
   }

   /** While on, the vanilla crosshair image is replaced by this one. */
   public static boolean replacesVanilla() {
      return enabled.value;
   }

   /** Whether the crosshair should use the attack color right now. */
   private static boolean canAttack() {
      if (!attackHighlight.value) {
         return false;
      }
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || !(mc.hitResult instanceof EntityHitResult hit)) {
         return false;
      }
      Entity target = hit.getEntity();
      boolean validTarget = attackTargets.value == 0 ? target instanceof Player : target instanceof LivingEntity;
      if (!validTarget || !target.isAlive()) {
         return false;
      }
      return !onlyWhenCharged.value || player.getAttackStrengthScale(0.0F) >= 1.0F;
   }

   /**
    * Replaces vanilla's crosshair image, which it would draw with this sprite at (x, y, width, height): draws
    * the chosen style, scaled around the centre of the screen.
    */
   public static void draw(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
      float s = scale.value;
      // Whole-pixel centre, as before, so scale 1 looks exactly like it used to.
      int cx = x + width / 2;
      int cy = y + height / 2;
      graphics.pose().pushMatrix();
      graphics.pose().translate((float)cx, (float)cy);
      graphics.pose().scale(s, s);
      if (style.value == VANILLA) {
         drawVanilla(graphics, pipeline, sprite, x - cx, y - cy, width, height);
      } else {
         drawShape(graphics, 0, 0);
      }
      graphics.pose().popMatrix();
   }

   /**
    * Minecraft's own crosshair shape. Tinted with the Color setting (and the outline and attack color),
    * or drawn exactly like vanilla, inverting what's behind it, when "Invert like vanilla" is on.
    */
   private static void drawVanilla(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
      boolean attacking = canAttack();
      if (invert.value && !attacking) {
         graphics.blitSprite(pipeline, sprite, x, y, width, height);
         return;
      }
      if (outline.value) {
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x - 1, y, width, height, OUTLINE_COLOR);
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x + 1, y, width, height, OUTLINE_COLOR);
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y - 1, width, height, OUTLINE_COLOR);
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y + 1, width, height, OUTLINE_COLOR);
      }
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, attacking ? attackColor.value : color.value);
   }

   /** Draws the custom crosshair centred on (cx, cy). */
   private static void drawShape(GuiGraphicsExtractor graphics, int cx, int cy) {
      int c = canAttack() ? attackColor.value : color.value;
      int t = thickness.value;
      int len = size.value;
      int g = gap.value;
      // Lines are centred on the middle pixel; for even thickness they lean up/left by half a pixel.
      int a = cx - t / 2;
      int b = cy - t / 2;
      boolean lines = style.value != DOT;
      boolean dot = style.value != CROSS;

      if (outline.value) {
         if (lines) {
            drawLines(graphics, a, b, t, len, g, 1, OUTLINE_COLOR);
         }
         if (dot) {
            graphics.fill(a - 1, b - 1, a + t + 1, b + t + 1, OUTLINE_COLOR);
         }
      }
      if (lines) {
         drawLines(graphics, a, b, t, len, g, 0, c);
      }
      if (dot) {
         graphics.fill(a, b, a + t, b + t, c);
      }
   }

   /** The four arms. (a, b) is the top-left of the centre square; grow widens each arm for the outline. */
   private static void drawLines(GuiGraphicsExtractor graphics, int a, int b, int t, int len, int gap, int grow, int c) {
      // left, right, up, down
      graphics.fill(a - gap - len - grow, b - grow, a - gap + grow, b + t + grow, c);
      graphics.fill(a + t + gap - grow, b - grow, a + t + gap + len + grow, b + t + grow, c);
      graphics.fill(a - grow, b - gap - len - grow, a + t + grow, b - gap + grow, c);
      graphics.fill(a - grow, b + t + gap - grow, a + t + grow, b + t + gap + len + grow, c);
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
