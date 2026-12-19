package org.vexclient.impl.ref;

import org.joml.Matrix3x2fStack;
import org.vexclient.common.ref.render.MatrixStackRef;

public class Matrix3x2fStackRef implements MatrixStackRef {
   public final Matrix3x2fStack stack;

   public Matrix3x2fStackRef(Matrix3x2fStack stack) {
      this.stack = stack;
   }

   public void push() {
      this.stack.pushMatrix();
   }

   public void pop() {
      this.stack.popMatrix();
   }

   public void scale(float x, float y) {
      this.stack.scale(x, y);
   }

   public void translate(float x, float y) {
      this.stack.translate(x, y);
   }

   public void rotate(float angle) {
      this.stack.rotate((float)Math.toRadians((double)angle));
   }

   public void rotate(float angle, float originX, float originY, float originZ) {
      this.translate(originX, originY);
      this.rotate(angle);
      this.translate(-originX, -originY);
   }
}
