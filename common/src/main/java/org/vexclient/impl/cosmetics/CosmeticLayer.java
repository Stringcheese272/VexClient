package org.vexclient.impl.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * Hats on the head, wings on the back, and a mini pet sitting on the player's left shoulder. Everyone
 * using VexClient sees them (the VexClient server sends what each player wears).
 */
public class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final CosmeticRenderer.Placement HAT = new CosmeticRenderer.Placement(0.0F, -8.25F, 0.0F, 1.0F);
   // Over a helmet (or a skull or pumpkin) the hat sits on top of it: armour stands a pixel out from the
   // head all round, so the hat grows by 10/8 about the head's middle (4 pixels down) and moves up to match.
   private static final CosmeticRenderer.Placement HAT_OVER_HELMET = new CosmeticRenderer.Placement(0.0F, -4.0F - 4.25F * 1.25F, 0.0F, 1.25F);
   // Wings hang between the shoulder blades, 3 pixels below the neck: higher up they would reach into
   // the back of the head, which sticks out further than the body.
   private static final CosmeticRenderer.Placement WINGS = new CosmeticRenderer.Placement(0.0F, 3.0F, 1.5F, 1.0F);
   // A chestplate or elytra stands a pixel off the back: the wings move back with it.
   private static final CosmeticRenderer.Placement WINGS_OVER_ARMOR = new CosmeticRenderer.Placement(0.0F, 3.0F, 2.6F, 1.0F);
   public static final float PET_SCALE = 0.5F;

   public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   /** One cosmetic on its own, its middle at the entity's middle (model y 12), for menu cards. */
   private void showcase(CosmeticHolder holder, AvatarRenderState state, SubmitNodeCollector nodes, PoseStack poseStack, int light) {
      String id = holder.vex$hat() != null ? holder.vex$hat() : holder.vex$wings() != null ? holder.vex$wings() : holder.vex$pet();
      CosmeticModels.Model model = CosmeticModels.get(id);
      if (model == null) {
         return;
      }
      CosmeticRenderer.Motion motion = new CosmeticRenderer.Motion(state.ageInTicks / 20.0F, 0.0F, 0.0F);
      CosmeticRenderer.Placement at = new CosmeticRenderer.Placement(-model.centerX, 12.0F + model.centerY, -model.centerZ, 1.0F);
      int colour = CosmeticModels.colourOf(id);
      nodes.submitCustomGeometry(poseStack, CosmeticRenderer.renderType(), (pose, out) -> CosmeticRenderer.draw(model, motion, at, pose, out, light, colour));
   }

   @Override
   public void submit(PoseStack poseStack, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot) {
      if (!(state instanceof CosmeticHolder holder)) {
         return;
      }
      if (holder.vex$showcase()) {
         this.showcase(holder, state, nodes, poseStack, light);
         return;
      }
      if (state.isInvisible) {
         return;
      }
      CosmeticModels.Model hat = CosmeticModels.get(holder.vex$hat());
      CosmeticModels.Model wings = CosmeticModels.get(holder.vex$wings());
      CosmeticModels.Model pet = CosmeticModels.get(holder.vex$pet());
      CosmeticModels.Model pet2 = CosmeticModels.get(holder.vex$pet2());
      if (hat == null && wings == null && pet == null && pet2 == null) {
         return;
      }
      CosmeticRenderer.Motion motion = new CosmeticRenderer.Motion(
         state.ageInTicks / 20.0F, state.walkAnimationPos, Math.max(0.0F, Math.min(1.0F, state.walkAnimationSpeed)));
      PlayerModel model = this.getParentModel();

      boolean chestArmor = !state.chestEquipment.isEmpty();
      if (hat != null) {
         CosmeticRenderer.Placement hatAt = state.headEquipment.isEmpty() ? HAT : HAT_OVER_HELMET;
         poseStack.pushPose();
         model.head.translateAndRotate(poseStack);
         int hatColour = CosmeticModels.colourOf(holder.vex$hat());
         nodes.submitCustomGeometry(poseStack, CosmeticRenderer.renderType(), (pose, out) -> CosmeticRenderer.draw(hat, motion, hatAt, pose, out, light, hatColour));
         poseStack.popPose();
      }
      if (wings != null && !state.isFallFlying) {
         poseStack.pushPose();
         model.body.translateAndRotate(poseStack);
         int wingsColour = CosmeticModels.colourOf(holder.vex$wings());
         nodes.submitCustomGeometry(poseStack, CosmeticRenderer.renderType(), (pose, out) -> CosmeticRenderer.draw(wings, motion, chestArmor ? WINGS_OVER_ARMOR : WINGS, pose, out, light, wingsColour));
         poseStack.popPose();
      }
      // Pets sit on the shoulders (pet on the left, pet2 on the right). They move with the body, so they
      // lean when you crouch, and bob a little as you walk. They do their idle animations: looking
      // around, wagging, pecking.
      if (!state.isFallFlying && !state.isAutoSpinAttack) {
         // Shoulder pads stand a pixel above the shoulder: the pets sit on them.
         float pads = chestArmor ? 1.0F : 0.0F;
         this.shoulderPet(pet, CosmeticModels.colourOf(holder.vex$pet()), 1.0F, pads, motion, model, poseStack, nodes, light);
         this.shoulderPet(pet2, CosmeticModels.colourOf(holder.vex$pet2()), -1.0F, pads, motion, model, poseStack, nodes, light);
      }
   }

   /** How high a pet floats above the shoulder (skin pixels): flying pets hover above head height. */
   public static float petLift(CosmeticModels.Model pet) {
      return "hover".equals(pet.gait) ? 19.0F * PET_SCALE : 0.0F;
   }

   /** One pet on a shoulder: side 1 is the left, -1 the right. */
   private void shoulderPet(CosmeticModels.Model pet, int colour, float side, float pads, CosmeticRenderer.Motion motion, PlayerModel model, PoseStack poseStack, SubmitNodeCollector nodes, int light) {
      if (pet == null) {
         return;
      }
      float walk = motion.walkSpeed();
      // The two shoulders bob out of step, like the arms swinging.
      float bob = Math.abs((float)Math.sin(motion.walkPos() * 0.6662F + (side < 0.0F ? (float)Math.PI / 2.0F : 0.0F))) * 0.6F * walk;
      float lift = petLift(pet) + bob + pads;
      // Body space: the shoulder's top is at y = 0 (y down). Each arm spans 4 to 8 pixels out from the
      // middle; the pet sits towards the outer side, 7 out, so it clears the head when you turn it.
      CosmeticRenderer.Placement at = new CosmeticRenderer.Placement(7.0F * side, -0.3F - lift, 0.0F, PET_SCALE);
      // The right-hand pet is a little behind in its idle animations, so the two don't move in step.
      CosmeticRenderer.Motion petMotion = new CosmeticRenderer.Motion(motion.t() + (side < 0.0F ? 1.7F : 0.0F), 0.0F, 0.0F);
      poseStack.pushPose();
      model.body.translateAndRotate(poseStack);
      nodes.submitCustomGeometry(poseStack, CosmeticRenderer.renderType(), (pose, out) -> CosmeticRenderer.draw(pet, petMotion, at, pose, out, light, colour));
      poseStack.popPose();
   }
}
