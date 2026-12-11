package org.vexclient.ui.resources;

import org.vexclient.common.ref.asset.IdentifierRef;
import org.vexclient.common.ref.render.MatrixStackRef;
import org.vexclient.config.Config;
import org.vexclient.ui.RenderScope;

/** Draws the VexClient logo with its wing flapping (or the still legacy logo when "Legacy logo" is on). */
public final class Logo {
   public static final IdentifierRef BODY = IdentifierRef.ofVex("textures/logo/logo_body.png");
   public static final IdentifierRef WING = IdentifierRef.ofVex("textures/logo/logo_wing.png");
   /** Where the wing joins the body, as a fraction of the logo's size. */
   private static final float ROOT_X = 0.63F;
   private static final float ROOT_Y = 0.53F;
   /** Flaps per second. */
   private static final float SPEED = 1.6F;

   private Logo() {
   }

   public static void draw(RenderScope scope, int x, int y, int size) {
      draw(scope, x, y, size, -1);
   }

   public static void draw(RenderScope scope, int x, int y, int size, int color) {
      if (Config.legacyLogo.value) {
         scope.drawTexture(Textures.LOGO_LEGACY, x, y, 0.0F, 0.0F, size, size, size, size, size, size, color);
         return;
      }
      double seconds = (System.currentTimeMillis() % 3_600_000L) / 1000.0;
      // 0 = wing spread out, 1 = folded towards the viewer; eased so it snaps down and drifts back up.
      float beat = (float)(0.5 - 0.5 * Math.cos(seconds * SPEED * 2.0 * Math.PI));
      float squash = 1.0F - 0.55F * beat * beat;
      MatrixStackRef matrices = scope.getMatrixStack();
      float rootX = x + size * ROOT_X;
      float rootY = y + size * ROOT_Y;
      matrices.push();
      matrices.translate(rootX, rootY);
      matrices.scale(squash, 1.0F - 0.08F * beat);
      matrices.translate(-rootX, -rootY);
      scope.drawTexture(WING, x, y, 0.0F, 0.0F, size, size, size, size, size, size, color);
      matrices.pop();
      scope.drawTexture(BODY, x, y, 0.0F, 0.0F, size, size, size, size, size, size, color);
   }
}
