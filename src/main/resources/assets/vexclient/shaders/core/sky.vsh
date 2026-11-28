#version 330

// Skys: vanilla's panorama vertex shader, but every point lands on the far plane (z = w), so the
// sky cube only shows where nothing of the world has been drawn.

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
out vec3 texCoord0;

void main() {
    gl_Position = (ProjMat * ModelViewMat * vec4(Position, 1.0)).xyww;

    texCoord0 = Position;
}
