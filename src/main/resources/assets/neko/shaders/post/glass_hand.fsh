#version 330

#moj_import <minecraft:globals.glsl>

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 DepthSize;
};

layout(std140) uniform GlassConfig {
    float Clear;
    float Style;
};

in vec2 texCoord;

out vec4 fragColor;

// The depth is cleared before the hand is drawn, so only the hand is nearer than a few blocks.
float handAt(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    return d < 0.99999 && 0.05 / max(1.0 - d, 0.000001) < 4.0 ? 1.0 : 0.0;
}

void main() {
    vec4 own = texture(InSampler, texCoord);
    if (handAt(texCoord) < 0.5) {
        fragColor = own;
        return;
    }
    vec2 aspect = vec2(InSize.y / InSize.x, 1.0);

    // Direction and closeness of the outline: it bends the light and shines.
    vec2 normal = vec2(0.0);
    float rim = 0.0;
    for (int i = 0; i < 10; i++) {
        float a = float(i) * 0.6283185;
        vec2 dir = vec2(cos(a), sin(a));
        for (int r = 1; r <= 3; r++) {
            float outside = 1.0 - handAt(texCoord + dir * aspect * float(r) * 0.004);
            normal += dir * outside;
            rim += outside / float(r);
        }
    }
    rim = clamp(rim / 8.75, 0.0, 1.0);

    // What is behind is rebuilt from the world around the hand, like frosted glass.
    vec2 bend = normal * aspect * 0.0026;
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = 1; i <= 40; i++) {
        float f = float(i) / 40.0;
        float a = float(i) * 2.3999632;
        vec2 uv = clamp(texCoord + bend + vec2(cos(a), sin(a)) * aspect * (f * 0.55), vec2(0.001), vec2(0.999));
        float weight = (1.0 - handAt(uv)) / (0.002 + f * f);
        sum += texture(InSampler, uv).rgb * weight;
        total += weight;
    }
    vec3 behind = total > 0.0 ? sum / total : own.rgb;

    vec3 color = mix(own.rgb, behind * 1.06 + 0.03, Clear);
    // A thin bright edge with a little rainbow in it and a slanted glare.
    vec3 tint = 0.6 + 0.4 * cos(6.2831 * (texCoord.x + texCoord.y) + vec3(0.0, 2.1, 4.2));
    color += rim * rim * (0.55 + 0.45 * tint);
    color += 0.10 * smoothstep(0.93, 1.0, sin((texCoord.x * 1.7 + texCoord.y) * 9.0)) * Clear;
    float time = GameTime * 1200.0;
    vec3 wheel = 0.5 + 0.5 * cos(6.2831 * (texCoord.x * 0.8 + texCoord.y + time * 0.12) + vec3(0.0, 2.1, 4.2));
    if (Style > 3.5) {
        vec2 p = texCoord * vec2(InSize.x / InSize.y, 1.0);
        float cloud = 0.5 + 0.5 * sin(p.x * 9.0 + time + 3.0 * sin(p.y * 7.0 - time * 0.6));
        vec2 cell = floor(p * 90.0);
        float star = step(0.985, fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453));
        star *= 0.5 + 0.5 * sin(time * 3.0 + cell.x);
        color = mix(vec3(0.05, 0.02, 0.14), vec3(0.45, 0.18, 0.65), cloud) + star + own.rgb * (1.0 - Clear) * 0.5 + rim * vec3(0.6, 0.5, 1.0);
    } else if (Style > 2.5) {
        color = mix(own.rgb, wheel * (0.45 + dot(own.rgb, vec3(0.6))), Clear) + rim * 0.4;
    } else if (Style > 1.5) {
        color = own.rgb * (1.0 - 0.75 * Clear) + wheel * clamp(rim * 2.2, 0.0, 1.0);
    } else if (Style > 0.5) {
        vec2 wave = vec2(sin(texCoord.y * 38.0 + time * 3.0), cos(texCoord.x * 31.0 + time * 2.4)) * 0.012;
        vec3 liquid = vec3(texture(InSampler, texCoord + wave * 1.3).r, texture(InSampler, texCoord + wave).g,
                texture(InSampler, texCoord + wave * 0.7).b);
        color = mix(color, liquid * vec3(0.75, 0.95, 1.15) + rim * 0.5, 0.45 * Clear);
    }
    fragColor = vec4(min(color, 1.0), 1.0);
}
