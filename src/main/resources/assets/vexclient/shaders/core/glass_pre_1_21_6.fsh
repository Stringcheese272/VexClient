#version 150

// Vex's glass (see glass.fsh), for 1.21.4 and 1.21.5, which set uniforms one by one instead of in
// blocks.

uniform vec4 ColorModulator;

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
