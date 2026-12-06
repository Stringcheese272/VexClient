package org.vexclient.impl.ui;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.vexclient.impl.cosmetics.CosmeticHolder;
import org.vexclient.impl.cosmetics.CosmeticLayer;
import org.vexclient.impl.cosmetics.CosmeticModels;
import org.vexclient.ui.RenderScope;

/**
 * Your character, drawn in a menu wearing whichever cape is being previewed. Works on the title
 * screen too: it needs no world, only your skin.
 */
public final class PlayerPreview {
   private static final int FULL_BRIGHT = 0xF000F0;
   private static Supplier<PlayerSkin> skin;

   private PlayerPreview() {
   }

   /**
    * Draws the character filling a box (menu units), turned by yaw degrees: 0 faces you, 180 shows
    * the back. cape is a VexClient cape id, or empty for none.
    */
   public static void render(RenderScope scope, String cape, int x, int y, int width, int height, float yaw, float pitch, float ageInTicks) {
      render(scope, cape, null, null, null, null, x, y, width, height, yaw, pitch, ageInTicks);
   }

   /**
    * One hat, wings or pet on its own, filling a box (menu units). yaw 0 shows its front; wings are
    * best seen from behind (180).
    */
   public static void renderItem(RenderScope scope, String id, int x, int y, int width, int height, float yaw, float pitch, float ageInTicks) {
      if (!(scope instanceof RenderScopeImpl impl)) {
         return;
      }
      CosmeticModels.Model model = CosmeticModels.get(id);
      if (model == null) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (skin == null) {
         skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
      }
      PlayerSkin base = skin.get();
      if (base == null) {
         return;
      }
      AvatarRenderState state = new AvatarRenderState();
      state.skin = new PlayerSkin(base.body(), null, null, base.model(), base.secure());
      state.lightCoords = FULL_BRIGHT;
      state.boundingBoxWidth = 0.6F;
      state.boundingBoxHeight = 1.8F;
      state.isInvisible = true;
      state.isInvisibleToPlayer = true;
      state.ageInTicks = ageInTicks;
      state.bodyRot = 180.0F + yaw;
      CosmeticHolder holder = (CosmeticHolder)state;
      String kind = model.kind;
      holder.vex$setOutfit("hat".equals(kind) ? id : null, "wings".equals(kind) ? id : null, "pet".equals(kind) ? id : null, null);
      holder.vex$setShowcase(true);
      // Fill about 80% of the box with the model's reach.
      float size = Math.min(width, height) * 0.8F / (model.radius * 2.0F / 16.0F);
      Quaternionf camera = new Quaternionf().rotateX(pitch * ((float)Math.PI / 180.0F));
      Quaternionf rotation = new Quaternionf().rotateZ((float)Math.PI).mul(camera);
      impl.addEntity(state, size, new Vector3f(0.0F, 0.75F, 0.0F), rotation, camera, x, y, x + width, y + height);
   }

   /**
    * The same, also wearing a hat, wings and pets (cosmetic ids, or null; pet on the left shoulder, pet2
    * on the right). The character shrinks to leave room above it for a tall hat or a flying pet.
    */
   public static void render(RenderScope scope, String cape, String hat, String wings, String pet, String pet2, int x, int y, int width, int height, float yaw, float pitch, float ageInTicks) {
      if (!(scope instanceof RenderScopeImpl impl)) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (skin == null) {
         skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
      }
      PlayerSkin base = skin.get();
      if (base == null) {
         return;
      }
      ClientAsset.Texture capeTexture = cape == null || cape.isEmpty() ? null
         : new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("vexclient", org.vexclient.impl.cosmetics.VexCapes.texture(cape)));

      AvatarRenderState state = new AvatarRenderState();
      state.skin = new PlayerSkin(base.body(), capeTexture, null, base.model(), base.secure());
      state.lightCoords = FULL_BRIGHT;
      state.boundingBoxWidth = 0.6F;
      state.boundingBoxHeight = 1.8F;
      state.showHat = true;
      state.showJacket = true;
      state.showLeftSleeve = true;
      state.showRightSleeve = true;
      state.showLeftPants = true;
      state.showRightPants = true;
      state.showCape = capeTexture != null;
      state.ageInTicks = ageInTicks;
      // A gentle idle sway of the cape.
      state.capeLean = 6.0F + (float)Math.sin(ageInTicks * 0.08F) * 3.0F;
      state.capeFlap = 0.0F;
      state.capeLean2 = 0.0F;
      state.bodyRot = 180.0F + yaw;
      state.yRot = 0.0F;
      state.xRot = 0.0F;
      ((CosmeticHolder)state).vex$setOutfit(hat, wings, pet, pet2);

      // How far the outfit reaches up (blocks): the hat's top, or a pet's above the shoulder. The player
      // model is 32 pixels tall drawn at 0.9375 scale: the head's top is 30 pixels up, the shoulders 22.5.
      float px = 0.9375F / 16.0F;
      float top = state.boundingBoxHeight;
      CosmeticModels.Model hatModel = CosmeticModels.get(hat);
      if (hatModel != null) {
         top = Math.max(top, (32.0F + 0.25F + hatModel.topY) * px);
      }
      for (String id : new String[]{pet, pet2}) {
         CosmeticModels.Model petModel = CosmeticModels.get(id);
         if (petModel != null) {
            top = Math.max(top, (24.0F + CosmeticLayer.petLift(petModel) + 0.3F + petModel.topY * CosmeticLayer.PET_SCALE) * px);
         }
      }
      // A little room above and below; the whole outfit fits the box.
      float shown = top + 0.2F;
      float size = height / shown;
      Quaternionf camera = new Quaternionf().rotateX(pitch * ((float)Math.PI / 180.0F));
      Quaternionf rotation = new Quaternionf().rotateZ((float)Math.PI).mul(camera);
      impl.addEntity(state, size, new Vector3f(0.0F, top / 2.0F + 0.0625F, 0.0F), rotation, camera, x, y, x + width, y + height);
   }
}
