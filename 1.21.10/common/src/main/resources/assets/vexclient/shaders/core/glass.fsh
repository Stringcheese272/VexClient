#version 330

// Vex's glass: the blurred game behind the screen, cut to a panel's shape.
// No #ifdef anywhere: VulkanMod converts shaders with its own parser, which crashes on preprocessor
// lines inside a uniform block. Versions that lay things out differently (26.3) override this file.

// Vanilla's transforms as 1.21.6 to 1.21.10 lay them out (with LineWidth). Not imported, to keep the file standalone.
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
    float LineWidth;
};

// The panel's rounded rectangle, the same texture its background is drawn with
uniform sampler2D Sampler0;
// The game behind the screen, blurred, the size of the framebuffer
uniform sampler2D Sampler1;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float mask = texture(Sampler0, texCoord0).a * vertexColor.a;
    if (mask == 0.0) {
        discard;
    }

    // The blurred copy lines up with the framebuffer being drawn to.
    vec2 screenUv = gl_FragCoord.xy / vec2(textureSize(Sampler1, 0));
    fragColor = vec4(texture(Sampler1, screenUv).rgb, mask) * ColorModulator;
}
