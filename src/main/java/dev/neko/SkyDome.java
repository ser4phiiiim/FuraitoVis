package dev.neko;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

import java.awt.Color;

/** An animated sky: a dome around the camera, farther than the terrain so that the depth test hides it. */
public final class SkyDome {
    private static final int AROUND = 48;
    private static final int UP = 22;

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.SKY_SHADER.enabled || client.world == null) return;
        int style = Plus.limit(Module.SKY_SHADER.setting(0), 3);
        float radius = client.options.getClampedViewDistance() * 16 * 1.6f + 32;
        double time = System.currentTimeMillis() % 3_600_000L / 1000.0;
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        MatrixStack.Entry entry = context.matrices().peek();
        for (int i = 0; i < AROUND; i++) {
            for (int j = 0; j < UP; j++) {
                int[][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int[] c : corners) {
                    double a = Math.PI * 2 * c[0] / AROUND;
                    double h = -0.25 + 1.25 * c[1] / UP;
                    point(buffer, entry, a, h * Math.PI / 2, radius, color(style, a, h, time));
                }
            }
        }
        if (style != 2 && style != 4 && style != 6 && style != 9) {
            for (int i = 0; i < 260; i++) {
                double a = i * 2.39996;
                double h = 0.08 + (i * 0.6180339 % 1) * 0.85;
                double size = 0.0012 + (i % 5) * 0.0004;
                int alpha = (int) (130 + 120 * Math.sin(time * 2 + i));
                int color = Math.max(0, Math.min(255, alpha)) << 24 | 0xFFFFFF;
                double e = h * Math.PI / 2;
                point(buffer, entry, a - size, e - size, radius * 0.99f, color);
                point(buffer, entry, a + size, e - size, radius * 0.99f, color);
                point(buffer, entry, a + size, e + size, radius * 0.99f, color);
                point(buffer, entry, a - size, e + size, radius * 0.99f, color);
            }
        }
    }

    private static int color(int style, double a, double h, double time) {
        float up = (float) Math.max(0, Math.min(1, h));
        return 0xFF000000 | switch (style) {
            case 1 -> {
                int sky = Ui.mix(0xFFFF5FA8, 0xFF1A0B3D, (float) Math.sqrt(up)) & 0xFFFFFF;
                // The striped sun of the eighties, in the north.
                double dx = Math.atan2(Math.sin(a - Math.PI * 1.5), Math.cos(a - Math.PI * 1.5));
                boolean sun = Math.hypot(dx, (h - 0.16) * 1.57) < 0.3 && (h > 0.17 || Math.floor(h * 45) % 2 == 0);
                yield sun ? Ui.mix(0xFFFF3D7F, 0xFFFFE066, (float) Math.min(1, h * 3)) & 0xFFFFFF : sky;
            }
            case 2 -> Color.HSBtoRGB((float) (a / (Math.PI * 2) + h * 0.4 + time * 0.04), 0.55f, 0.95f) & 0xFFFFFF;
            case 3 -> {
                double n = Math.sin(a * 3 + h * 7 + time * 0.15) * Math.sin(a * 5 - h * 11 - time * 0.1);
                yield Ui.mix(0xFF05030F, n > 0 ? 0xFF7A2CA8 : 0xFF14568F, (float) Math.abs(n)) & 0xFFFFFF;
            }
            case 4 -> {
                int low = Ui.mix(0xFFFF9A4A, 0xFFE4567A, (float) Math.min(1, up * 3)) & 0xFFFFFF;
                double cloud = Math.max(0, Math.sin(a * 4 + time * 0.05) * Math.sin(h * 26 + a * 2));
                int sky = Ui.mix(0xFF000000 | low, 0xFF2B2F6B, (float) Math.min(1, up * 1.6)) & 0xFFFFFF;
                yield Ui.mix(0xFF000000 | sky, 0xFFFFC9A0, (float) (cloud * 0.5 * (1 - up))) & 0xFFFFFF;
            }
            case 5 -> {
                double n = Math.sin(a * 2 + Math.sin(h * 5 + time * 0.1) * 2) * Math.sin(h * 6 - a);
                double m = Math.sin(a * 4 - h * 3 + time * 0.07);
                int base = Ui.mix(0xFF07040F, 0xFF3A1466, (float) Math.abs(n)) & 0xFFFFFF;
                yield Ui.mix(0xFF000000 | base, 0xFFD6448C, (float) (Math.max(0, m * n) * 0.8)) & 0xFFFFFF;
            }
            case 6 -> {
                double column = Math.floor(a / (Math.PI * 2) * AROUND);
                double fall = (h * 1.5 + time * (0.15 + Math.abs(Math.sin(column * 12.9)) * 0.35) + column * 0.37) % 1;
                yield Ui.mix(0xFF020A04, 0xFF2CF06A, (float) Math.pow(Math.max(0, 1 - fall), 3)) & 0xFFFFFF;
            }
            case 7 -> {
                double dx = Math.atan2(Math.sin(a - Math.PI * 0.5), Math.cos(a - Math.PI * 0.5));
                double moon = Math.hypot(dx * 0.8, (h - 0.45) * 1.57);
                if (moon < 0.17) yield 0xD9303A;
                int sky = Ui.mix(0xFF2A0509, 0xFF070104, up) & 0xFFFFFF;
                yield Ui.mix(0xFF000000 | sky, 0xFF8E1420, (float) Math.max(0, 0.7 - (moon - 0.17) * 2.2)) & 0xFFFFFF;
            }
            case 8 -> {
                double wave = Math.sin(a * 6 + time * 0.8 + h * 12) * Math.sin(a * 9 - time * 0.5 - h * 8);
                int sea = Ui.mix(0xFF0A5C78, 0xFF031524, up) & 0xFFFFFF;
                yield Ui.mix(0xFF000000 | sea, 0xFF7FF3E0, (float) (Math.pow(Math.max(0, wave), 3) * 0.7)) & 0xFFFFFF;
            }
            case 9 -> {
                double cloud = Math.sin(a * 3 + time * 0.2) * Math.sin(h * 9 - a * 2 + time * 0.1);
                int sky = Ui.mix(0xFF1B1F2A, 0xFF4A5266, (float) Math.abs(cloud)) & 0xFFFFFF;
                // A flash now and then, in one part of the sky.
                double phase = time % 7;
                double flash = phase < 0.25 ? (1 - phase * 4) * Math.max(0, Math.cos(a - time * 0.9)) : 0;
                yield Ui.mix(0xFF000000 | sky, 0xFFDCE6FF, (float) flash) & 0xFFFFFF;
            }
            default -> {
                int night = Ui.mix(0xFF0B2233, 0xFF030612, up) & 0xFFFFFF;
                double wave = 0.42 + 0.12 * Math.sin(a * 3 + time * 0.4) + 0.06 * Math.sin(a * 7 - time * 0.7);
                double glow = Math.max(0, 1 - Math.abs(h - wave) * 4.5) * (0.6 + 0.4 * Math.sin(a * 24 + time * 1.5));
                yield Ui.mix(0xFF000000 | night, h > wave ? 0xFF8B5CF6 : 0xFF34F5B0, (float) Math.max(0, glow)) & 0xFFFFFF;
            }
        };
    }

    private static void point(VertexConsumer buffer, MatrixStack.Entry entry, double around, double up, float r, int color) {
        buffer.vertex(entry, (float) (Math.cos(around) * Math.cos(up) * r), (float) (Math.sin(up) * r),
                (float) (Math.sin(around) * Math.cos(up) * r)).color(color);
    }
}
