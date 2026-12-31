#version 330

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 DepthSize;
};

layout(std140) uniform BlurConfig {
    float Start;
    float End;
    float Radius;
};

in vec2 texCoord;

out vec4 fragColor;

// Distance to the pixel in blocks; 0.05 is the near plane of the game camera.
float distanceAt(vec2 uv) {
    return 0.05 / max(1.0 - texture(DepthSampler, uv).r, 0.000001);
}

float amountAt(vec2 uv) {
    return smoothstep(Start, End, distanceAt(uv));
}

// One pass of ten samples on a spiral, turned differently in every pixel. Several times cheaper
// than the old two passes of seventeen.
void main() {
    vec4 center = texture(InSampler, texCoord);
    float amount = amountAt(texCoord);
    if (amount <= 0.0) {
        fragColor = center;
        return;
    }
    float turn = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) * 6.2831853;
    vec4 sum = center;
    float total = 1.0;
    for (int i = 0; i < 10; i++) {
        float a = turn + float(i) * 2.3999632;
        float r = sqrt((float(i) + 0.5) / 10.0) * Radius * amount;
        vec2 uv = texCoord + vec2(cos(a), sin(a)) * r / InSize;
        // Sharp near things must not smear into the blurred background.
        float weight = amountAt(uv);
        sum += texture(InSampler, uv) * weight;
        total += weight;
    }
    fragColor = vec4((sum / total).rgb, 1.0);
}
