#version 330

// Skys: vanilla's panorama vertex shader, but every point lands on the far plane (z = w), so the
// sky cube only shows where nothing of the world has been drawn. The model-view matrix only turns
// the cube; its translation column carries the animation data (time, which sky, strength).

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
out vec3 texCoord0;
flat out vec3 skyData;

void main() {
    gl_Position = (ProjMat * vec4(mat3(ModelViewMat) * Position, 1.0)).xyww;

    texCoord0 = Position;
    skyData = ModelViewMat[3].xyz;
}
