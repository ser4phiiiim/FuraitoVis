package dev.furaito;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

import java.awt.Color;

/** An animated sky: a dome around the camera, farther than the terrain so that the depth test hides it. */
public final class SkyDome {
    private static final int AROUND = 72;
    private static final int UP = 30;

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
        if (style != 2) {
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
