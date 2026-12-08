#version 330
#extension GL_ARB_separate_shader_objects : require

// Skys: vanilla's panorama vertex shader, but every point lands on the far plane (z = w), so the
// sky cube only shows where nothing of the world has been drawn. The model-view matrix only turns
// the cube; its translation column carries the animation data (time, which sky, strength).
// 26.3 needs explicit locations.

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 0) out vec3 texCoord0;
layout(location = 1) out vec3 skyData;

void main() {
    vec4 clip = ProjMat * vec4(mat3(ModelViewMat) * Position, 1.0);
    // 26.3 uses reversed depth: the far plane is z = 0.
    gl_Position = vec4(clip.xy, 0.0, clip.w);

    texCoord0 = Position;
    skyData = ModelViewMat[3].xyz;
}
