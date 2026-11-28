#version 330
// 26.3 compiles shaders through SPIR-V, which needs every input and output's location.
#ifdef EXPLICIT_LOCATIONS
#extension GL_ARB_separate_shader_objects : require
#endif

// Vex's glass: the blurred game behind the screen, cut to a panel's shape. For 1.21.6 and
// later; glass_pre_1_21_6.fsh (with glass.json, the program 1.21.4 loads) is for older versions.

// Vanilla's transforms, laid out as the version has them: 1.21.6 to 1.21.10 end with LineWidth, which
// 1.21.11 dropped (GlassRenderer defines HAS_LINE_WIDTH there), and 26.3 moved TextureMat up
// (TEXTURE_MAT_SECOND). Not imported: the include only exists from 1.21.6, and 1.21.4 and 1.21.5 still
// read every shader's imports while loading resources.
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
#ifdef TEXTURE_MAT_SECOND
    mat4 TextureMat;
#endif
    vec4 ColorModulator;
    vec3 ModelOffset;
#ifndef TEXTURE_MAT_SECOND
    mat4 TextureMat;
#endif
#ifdef HAS_LINE_WIDTH
    float LineWidth;
#endif
};

// The panel's rounded rectangle, the same texture its background is drawn with
uniform sampler2D Sampler0;
// The game behind the screen, blurred, the size of the framebuffer
uniform sampler2D Sampler1;

#ifdef EXPLICIT_LOCATIONS
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;
#else
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;
#endif

void main() {
    float mask = texture(Sampler0, texCoord0).a * vertexColor.a;
    if (mask == 0.0) {
        discard;
    }

    // The blurred copy lines up with the framebuffer being drawn to.
    vec2 screenUv = gl_FragCoord.xy / vec2(textureSize(Sampler1, 0));
    fragColor = vec4(texture(Sampler1, screenUv).rgb, mask) * ColorModulator;
}
