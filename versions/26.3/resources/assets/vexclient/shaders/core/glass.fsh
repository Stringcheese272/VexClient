#version 330
// 26.3 compiles shaders through SPIR-V, which needs every input and output's location.
#extension GL_ARB_separate_shader_objects : require

// Vex's glass for 26.3: the blurred game behind the screen, cut to a panel's shape. No #ifdef inside
// the uniform block, as VulkanMod-style shader converters crash on it.

// Vanilla's transforms as 26.3 lays them out (TextureMat second).
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

// The panel's rounded rectangle, the same texture its background is drawn with
uniform sampler2D Sampler0;
// The game behind the screen, blurred, the size of the framebuffer
uniform sampler2D Sampler1;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
    float mask = texture(Sampler0, texCoord0).a * vertexColor.a;
    if (mask == 0.0) {
        discard;
    }

    // The blurred copy lines up with the framebuffer being drawn to.
    vec2 screenUv = gl_FragCoord.xy / vec2(textureSize(Sampler1, 0));
    fragColor = vec4(texture(Sampler1, screenUv).rgb, mask) * ColorModulator;
}
