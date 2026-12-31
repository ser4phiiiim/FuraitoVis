#version 330

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;

layout(std140) uniform MotionConfig {
    float Amount;
    float Trail;
};

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 now = texture(InSampler, texCoord);
    vec4 before = texture(PrevSampler, texCoord);
    // Alpha says whether there is a previous frame at all; without one the picture stays as it is.
    float amount = before.a > 0.5 ? Amount : 0.0;
    vec3 color = Trail > 0.5 ? max(now.rgb, mix(now.rgb, before.rgb, amount)) : mix(now.rgb, before.rgb, amount);
    fragColor = vec4(color, 1.0);
}
