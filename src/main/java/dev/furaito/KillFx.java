package dev.furaito;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Kill effects that are drawn by hand: spiral, firework, rings and black hole. */
public final class KillFx {
    private record Burst(Vec3d at, int kind, long start) {}

    private static final long LIFE = 1600;
    private static final List<Burst> LIST = new ArrayList<>();

    static void spawn(Vec3d at, int kind) {
        LIST.add(new Burst(at, kind, System.currentTimeMillis()));
    }

    public static void render(WorldRenderContext context) {
        long now = System.currentTimeMillis();
        LIST.removeIf(b -> now - b.start > LIFE);
        if (LIST.isEmpty()) return;
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        MatrixStack.Entry entry = context.matrices().peek();
        for (Burst b : LIST) {
            float t = (now - b.start) / (float) LIFE;
            int alpha = (int) (255 * (1 - t * t)) << 24;
            Vec3d base = b.at.subtract(context.worldState().cameraRenderState.pos);
            for (int i = 0; i < 90; i++) {
                double a = i * 2.39996;
                double x, y, z;
                int color = Config.rgb();
                switch (b.kind) {
                    case 5 -> {
                        double r = 0.8 * (1 - t * 0.5);
                        x = Math.cos(i * 0.35 + t * 9) * r;
                        z = Math.sin(i * 0.35 + t * 9) * r;
                        y = i / 90.0 * 3 * Math.min(1, t * 2) + t;
                    }
                    case 6 -> {
                        double v = 1 - 2 * (i + 0.5) / 90;
                        double r = Math.sqrt(1 - v * v);
                        double spread = 2.6 * (1 - (1 - t) * (1 - t));
                        x = Math.cos(a) * r * spread;
                        y = 1.5 + v * spread - t * t * 1.5;
                        z = Math.sin(a) * r * spread;
                        color = Color.HSBtoRGB(i / 90f, 0.7f, 1f);
                    }
                    case 7 -> {
                        double r = 0.3 + t * 2.5;
                        double turn = Math.PI * 2 * (i % 30) / 30;
                        x = Math.cos(turn) * r;
                        z = Math.sin(turn) * r;
                        y = 0.1 + (i / 30) * 0.7;
                    }
                    default -> {
                        double r = 2.4 * Math.pow(1 - t, 1.5) * (0.4 + i % 7 / 10.0);
                        double turn = a + t * t * 14;
                        x = Math.cos(turn) * r;
                        z = Math.sin(turn) * r;
                        y = 1 + Math.sin(a * 3) * r * 0.25;
                        color = i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0x7B2FF7 : 0x14101E;
                    }
                }
                cube(buffer, entry, base.add(x, y, z), 0.045f, alpha | color & 0xFFFFFF);
            }
        }
    }

    private static void cube(VertexConsumer buffer, MatrixStack.Entry entry, Vec3d c, float s, int color) {
        float x = (float) c.x, y = (float) c.y, z = (float) c.z;
        float[][] q = {{-s, -s, 0, s, -s, 0, s, s, 0, -s, s, 0}, {0, -s, -s, 0, -s, s, 0, s, s, 0, s, -s},
                {-s, 0, -s, s, 0, -s, s, 0, s, -s, 0, s}};
        for (float[] f : q) {
            for (int i = 0; i < 12; i += 3) buffer.vertex(entry, x + f[i], y + f[i + 1], z + f[i + 2]).color(color);
        }
    }
}
