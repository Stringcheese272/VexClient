#version 330
#extension GL_ARB_separate_shader_objects : require
// 26.3 copy of the shared sky.fsh with explicit locations, which 26.3 needs.

// Skys: draws the sky cube, and animates some of the skies.
// skyData: x = time in seconds, y = which animation (0 none, 1 northern lights, 2 galaxy,
// 3 nebula, 4 storm), z = strength.

uniform samplerCube Sampler0;

layout(location = 0) in vec3 texCoord0;
layout(location = 1) in vec3 skyData;

layout(location = 0) out vec4 fragColor;

float hash13(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

vec3 rotateY(vec3 d, float a) {
    float c = cos(a), s = sin(a);
    return vec3(c * d.x + s * d.z, d.y, -s * d.x + c * d.z);
}

float lum(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

// Small stars that twinkle, scattered over the sky.
float stars(vec3 d, float scale, float density, float t) {
    vec3 g = d * scale;
    vec3 cell = floor(g);
    float h = hash13(cell);
    if (h > density) {
        return 0.0;
    }
    vec3 r = vec3(hash13(cell + 1.7), hash13(cell + 4.3), hash13(cell + 9.1));
    vec3 p = normalize((cell + 0.25 + 0.5 * r) / scale);
    float dist = length(d - p) * scale;
    float twinkle = 0.45 + 0.55 * sin(t * (1.2 + 3.5 * r.x) + h * 60.0);
    return smoothstep(0.14, 0.0, dist) * max(twinkle, 0.0) * (0.6 + 0.4 * r.y);
}

// Stars already painted in the sky blink: a point brighter than what's around it.
float twinkleOld(vec3 d, vec3 base, float t) {
    float off = 0.006;
    vec3 a = texture(Sampler0, normalize(d + vec3(off, 0.0, 0.0))).rgb
           + texture(Sampler0, normalize(d - vec3(off, 0.0, 0.0))).rgb
           + texture(Sampler0, normalize(d + vec3(0.0, off, 0.0))).rgb
           + texture(Sampler0, normalize(d - vec3(0.0, 0.0, off))).rgb;
    float contrast = lum(base) - lum(a) * 0.25;
    float star = smoothstep(0.08, 0.3, contrast);
    float h = hash13(floor(d * 220.0));
    float tw = 0.5 + 0.5 * sin(t * (1.5 + 3.0 * h) + h * 50.0);
    return mix(1.0, 0.35 + 0.95 * tw, star);
}

// A shooting star now and then, high in the sky.
float shootingStars(vec3 d, float t) {
    float total = 0.0;
    for (int i = 0; i < 2; i++) {
        float period = 6.0 + float(i) * 3.7;
        float k = floor((t + float(i) * 2.3) / period);
        float local = (t + float(i) * 2.3) - k * period;
        float dur = 0.9;
        if (local > dur || hash11(k * 7.13 + float(i)) > 0.7) {
            continue;
        }
        float a = hash11(k * 3.7 + 1.0) * 6.2831;
        float e = 0.45 + 0.6 * hash11(k * 5.3 + 2.0);
        vec3 s = normalize(vec3(cos(a), e, sin(a)));
        vec3 dir = normalize(cross(s, vec3(hash11(k + 3.0) - 0.5, 0.3, hash11(k + 4.0) - 0.5)));
        dir = normalize(dir - vec3(0.0, abs(dir.y) * 1.5, 0.0));
        float p = local / dur;
        vec3 head = normalize(s + dir * p * 0.55);
        vec3 tail = normalize(s + dir * max(p * 0.55 - 0.2, 0.0));
        vec3 ba = head - tail;
        float along = clamp(dot(d - tail, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
        float dist = length(d - tail - ba * along);
        float fade = sin(3.14159 * p);
        total += smoothstep(0.003, 0.0, dist) * along * along * fade;
    }
    return total;
}

vec3 aurora(vec3 d, float t) {
    if (d.y <= 0.0) {
        return vec3(0.0);
    }
    float elev = asin(clamp(d.y, 0.0, 1.0));
    float az = atan(d.z, d.x);
    vec3 total = vec3(0.0);
    for (int i = 0; i < 2; i++) {
        float fi = float(i);
        float base = 0.30 + fi * 0.16 + 0.09 * sin(az * 2.0 + t * 0.13 + fi * 2.1) + 0.04 * sin(az * 5.0 - t * 0.29 + fi);
        float v = elev - base;
        float band = smoothstep(-0.015, 0.02, v) * exp(-max(v, 0.0) * (6.0 + fi * 3.0));
        float rays = 0.55 + 0.45 * sin(az * (55.0 + fi * 20.0) + 3.5 * sin(az * 6.0 + t * 0.55 + fi) + t * 1.1);
        float wave = 0.35 + 0.65 * (0.5 + 0.5 * sin(az * 3.0 - t * 0.21 + fi * 3.0));
        vec3 col = mix(vec3(0.15, 1.0, 0.55), vec3(0.65, 0.25, 1.0), clamp(max(v, 0.0) * 3.0 + fi * 0.25, 0.0, 1.0));
        total += col * band * rays * wave * (0.55 - fi * 0.2);
    }
    return total * smoothstep(0.0, 0.12, d.y);
}

void main() {
    float t = skyData.x;
    int mode = int(skyData.y + 0.5);
    float strength = skyData.z;
    vec3 d = normalize(texCoord0);

    if (mode == 2) {
        d = rotateY(d, t * 0.01 * strength);
    } else if (mode == 3) {
        d = rotateY(d, t * 0.006 * strength);
    } else if (mode == 4) {
        d = rotateY(d, t * 0.004 * strength);
    }

    vec4 base = texture(Sampler0, d);
    vec3 col = base.rgb;

    if (mode == 1) {
        float az = atan(d.z, d.x);
        float elev = asin(clamp(d.y, -1.0, 1.0));
        // The painted aurora ripples.
        float green = clamp(col.g - max(col.r, col.b), 0.0, 1.0);
        col *= 1.0 + strength * green * 1.4 * sin(az * 5.0 + t * 0.7 + elev * 9.0);
        col *= mix(1.0, twinkleOld(d, base.rgb, t), strength);
        col += aurora(d, t) * strength;
        col += vec3(stars(d, 160.0, 0.18, t)) * strength * smoothstep(-0.05, 0.2, d.y);
        col += vec3(0.9, 0.95, 1.0) * shootingStars(d, t) * strength;
    } else if (mode == 2) {
        col *= mix(1.0, twinkleOld(d, base.rgb, t), strength);
        col += vec3(stars(d, 200.0, 0.2, t)) * strength;
        col += vec3(1.0, 0.95, 0.9) * shootingStars(d, t) * strength;
    } else if (mode == 3) {
        float sat = max(col.r, max(col.g, col.b)) - min(col.r, min(col.g, col.b));
        float glow = sin(t * 0.45 + dot(d, vec3(3.0, 2.0, 1.5)) * 3.0) * 0.5 + 0.5 * sin(t * 0.3 - dot(d, vec3(-1.0, 2.5, 2.0)) * 4.0);
        col *= 1.0 + strength * sat * 0.5 * glow;
        col *= mix(1.0, twinkleOld(d, base.rgb, t), strength);
        col += vec3(stars(d, 180.0, 0.16, t)) * strength;
    } else if (mode == 4) {
        float k = floor(t / 3.5);
        float local = t - k * 3.5;
        if (hash11(k * 1.37) < 0.6) {
            float a = hash11(k * 2.11) * 6.2831;
            vec3 fd = normalize(vec3(cos(a), 0.25 + 0.4 * hash11(k * 4.7), sin(a)));
            float flash = exp(-local * 7.0) + 0.7 * step(0.16, local) * exp(-max(local - 0.16, 0.0) * 9.0);
            float near = 0.35 + 1.6 * pow(max(dot(d, fd), 0.0), 8.0);
            col += vec3(0.75, 0.8, 1.0) * flash * near * strength * (0.25 + lum(col));
        }
    }

    fragColor = vec4(col, base.a);
}
