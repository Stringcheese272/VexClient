package org.vexclient.impl.features.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.resources.Identifier;
import org.vexclient.impl.compat.McCompat;
import org.vexclient.mod.mods.SkysMod;

/**
 * Draws the Skys mod's skybox with Minecraft's panorama cube, turned with the camera and at the
 * player's field of view, in place of the sky disc.
 */
public final class SkyBox {
   private static final Map<String, CubeMap> CUBES = new HashMap<>();
   /** Set while our cube draws, so its field of view can be swapped for the player's. */
   private static boolean drawing;
   /** Set when the sky was already drawn this frame (26.3 draws it before the sky pass starts). */
   private static boolean drawnEarly;

   private SkyBox() {
   }

   public static boolean drawing() {
      return drawing;
   }

   /**
    * Puts the animation data in the cube's model-view translation, which the sky shader reads
    * instead of moving the cube (the cube only turns).
    */
   public static void encode(org.joml.Matrix4f m) {
      m.m30(SkysMod.animationTime());
      m.m31((float)SkysMod.animation());
      m.m32(SkysMod.animationStrength());
   }

   public static float fov() {
      return Minecraft.getInstance().options.fov().get().floatValue();
   }

   /** Called at the start of the sky pass on versions that draw the sky in one pass (26.3). */
   public static void renderEarly() {
      render();
      drawnEarly = true;
   }

   /** Called where the sky disc would be drawn; skips if the sky was already drawn this frame. */
   public static void renderInPlaceOfDisc() {
      if (drawnEarly) {
         drawnEarly = false;
         return;
      }
      render();
   }

   private static void render() {
      Minecraft mc = Minecraft.getInstance();
      CubeMap cube = CUBES.computeIfAbsent(SkysMod.skyId(), id -> {
         Identifier location = Identifier.fromNamespaceAndPath("vexclient", "textures/sky/" + id + "/panorama");
         // Load the six faces now: CubeMap.registerTextures only registers them for the next resource reload.
         mc.getTextureManager().registerAndLoad(location, new CubeMapTexture(location));
         return new CubeMap(location);
      });
      Camera camera = McCompat.camera();
      RenderSystem.backupProjectionMatrix();
      drawing = true;
      try {
         // The cube turns the opposite way to the world for the same yaw, so flip it to keep the sky still.
         cube.render(camera.xRot(), -camera.yRot());
      } finally {
         drawing = false;
         RenderSystem.restoreProjectionMatrix();
      }
   }

   /**
    * The pipeline the cube draws with: the panorama's, but its vertex shader puts every point on the
    * far plane, and it only draws where the depth there is still clear and never writes depth. So
    * the sky fills the background whether it is drawn before the world or (as with some
    * performance mods) after the solid blocks, instead of painting over them.
    */
   public static com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      if (pipeline == null) {
         pipeline = McCompat.skyPipeline(Identifier.fromNamespaceAndPath("vexclient", "pipeline/sky"), Identifier.fromNamespaceAndPath("vexclient", "core/sky"));
      }
      return pipeline;
   }

   private static com.mojang.blaze3d.pipeline.RenderPipeline pipeline;
}
