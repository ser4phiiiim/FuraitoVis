#version 330

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 DepthSize;
};

layout(std140) uniform GlassConfig {
    float Clear;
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
    for (int i = 0; i < 16; i++) {
        float a = float(i) * 0.3926991;
        vec2 dir = vec2(cos(a), sin(a));
        for (int r = 1; r <= 3; r++) {
            float outside = 1.0 - handAt(texCoord + dir * aspect * float(r) * 0.004);
            normal += dir * outside;
            rim += outside / float(r);
        }
    }
    rim = clamp(rim / 14.0, 0.0, 1.0);

    // What is behind is rebuilt from the world around the hand, like frosted glass.
    vec2 bend = normal * aspect * 0.0016;
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = 1; i <= 96; i++) {
        float f = float(i) / 96.0;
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
    fragColor = vec4(min(color, 1.0), 1.0);
}
