#version 330

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 DepthSize;
};

layout(std140) uniform BlurConfig {
    vec2 BlurDir;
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

void main() {
    vec4 center = texture(InSampler, texCoord);
    float amount = amountAt(texCoord);
    if (amount <= 0.0) {
        fragColor = center;
        return;
    }
    vec2 texel = BlurDir / InSize;
    vec4 sum = center;
    float total = 1.0;
    for (int i = 1; i <= 8; i++) {
        float shift = float(i) / 8.0 * Radius * amount;
        for (int side = -1; side <= 1; side += 2) {
            vec2 uv = texCoord + texel * shift * float(side);
            // Sharp near things must not smear into the blurred background.
            float weight = (1.0 - float(i) / 10.0) * amountAt(uv);
            sum += texture(InSampler, uv) * weight;
            total += weight;
        }
    }
    fragColor = vec4((sum / total).rgb, 1.0);
}
