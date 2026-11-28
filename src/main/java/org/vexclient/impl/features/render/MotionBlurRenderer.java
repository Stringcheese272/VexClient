package org.vexclient.impl.features.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostChainConfig;
import net.minecraft.resources.Identifier;
import org.vexclient.core.VexClient;
import org.vexclient.mod.mods.MotionBlurMod;

/**
 * Motion blur as a post effect (assets/vexclient/post_effect/motion_blur.json): each frame is
 * mixed with a kept copy of the frames before it, so moving things leave a short trail.
 */
public final class MotionBlurRenderer {
   private static final Identifier EFFECT = Identifier.fromNamespaceAndPath("vexclient", "post_effect/motion_blur.json");
   private static final CachedOrthoProjectionMatrixBuffer PROJECTION = new CachedOrthoProjectionMatrixBuffer("vex motion blur", 0.1F, 1000.0F, false);
   private static final CrossFrameResourcePool POOL = new CrossFrameResourcePool(3);
   private static PostChain chain;
   private static int chainStrength = -1;
   private static boolean failed;

   private MotionBlurRenderer() {
   }

   public static void apply() {
      if (!MotionBlurMod.isActive()) {
         if (chain != null) {
            close();
         }
         return;
      }

      int strength = MotionBlurMod.getStrength();
      if (chain == null || chainStrength != strength) {
         if (failed && chainStrength == strength) {
            return;
         }
         close();
         chainStrength = strength;
         chain = load(strength / 100.0F);
         failed = chain == null;
         if (chain == null) {
            return;
         }
      }

      chain.process(VexClient.client.getMainRenderTarget(), POOL);
      POOL.endFrame();
   }

   private static void close() {
      if (chain != null) {
         chain.close();
         chain = null;
      }
   }

   private static PostChain load(float strength) {
      try (Reader reader = VexClient.client.getResourceManager().getResourceOrThrow(EFFECT).openAsReader()) {
         JsonElement json = JsonParser.parseReader(reader);
         setStrength(json, strength);
         PostChainConfig config = PostChainConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
         return PostChain.load(config, VexClient.client.getTextureManager(), LevelTargetBundle.MAIN_TARGETS, Identifier.fromNamespaceAndPath("vexclient", "motion_blur"), PROJECTION);
      } catch (Exception e) {
         VexClient.LOGGER.error("Couldn't load motion blur", e);
         return null;
      }
   }

   private static void setStrength(JsonElement json, float strength) {
      if (json.isJsonArray()) {
         json.getAsJsonArray().forEach((element) -> setStrength(element, strength));
      } else if (json.isJsonObject()) {
         JsonObject object = json.getAsJsonObject();
         if (object.has("name") && object.get("name").getAsString().equals("Strength")) {
            object.addProperty("value", strength);
         }
         object.entrySet().forEach((entry) -> setStrength(entry.getValue(), strength));
      }
   }

}
