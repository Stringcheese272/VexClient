package org.vexclient.common.ref.render;

public interface MatrixStackRef {
   void push();

   void pop();

   void translate(float var1, float var2);

   void scale(float var1, float var2);

   void rotate(float var1, float var2, float var3, float var4);

   void rotate(float var1);
}
