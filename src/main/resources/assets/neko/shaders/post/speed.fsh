#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

// A blur away from the middle of the screen; the middle stays sharp.
void main() {
    vec2 away = texCoord - 0.5;
    float strength = smoothstep(0.12, 0.6, length(away)) * 0.09;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        sum += texture(InSampler, texCoord - away * strength * float(i) / 7.0).rgb;
    }
    fragColor = vec4(sum / 8.0, 1.0);
}
