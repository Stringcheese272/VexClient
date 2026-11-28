#version 330
#extension GL_ARB_separate_shader_objects : require

// Skys: vanilla's panorama vertex shader, but every point lands on the far plane (z = w), so the
// sky cube only shows where nothing of the world has been drawn. 26.3 needs explicit locations.

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 0) out vec3 texCoord0;

void main() {
    gl_Position = (ProjMat * ModelViewMat * vec4(Position, 1.0)).xyww;

    texCoord0 = Position;
}
