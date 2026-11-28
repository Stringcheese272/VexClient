#version 330
// 26.3 compiles shaders through SPIR-V, which needs every input and output's location.
#extension GL_ARB_separate_shader_objects : require

// VexClient motion blur: mixes this frame with the blurred frames before it.
uniform sampler2D InSampler;
uniform sampler2D PrevSampler;

layout(std140) uniform MotionBlurConfig {
    float Strength;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main(){
    vec3 current = texture(InSampler, texCoord).rgb;
    vec3 previous = texture(PrevSampler, texCoord).rgb;
    fragColor = vec4(mix(current, previous, Strength), 1.0);
}
