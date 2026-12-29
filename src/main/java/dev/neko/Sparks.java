package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Our own particles. They are drawn by the mod, so the game's particle settings can't hide them.
 */
public final class Sparks {
    public static final int DIAMOND = 0, PETAL = 1, STAR = 2, HEART = 3, BUBBLE = 4, FLAKE = 5;

    private record Spark(Vec3d from, Vec3d speed, long start, long life, int color, float size, int shape) {
        /** Position after the given number of seconds, with a light sway. */
        Vec3d at(double t) {
            double sway = from.x * 7 + from.z * 3;
            return from.add(speed.x * t + Math.sin(t * 2 + sway) * 0.15, speed.y * t,
                    speed.z * t + Math.cos(t * 2 + sway) * 0.15);
        }
    }

    private static final List<Spark> LIST = new ArrayList<>();
    private static final Random RANDOM = new Random();

    public static boolean empty() {
        return LIST.isEmpty();
    }

    public static void clear() {
        LIST.clear();
    }

    public static void add(Vec3d from, Vec3d speed, long life, int color, float size, int shape) {
        if (LIST.size() < 1500) LIST.add(new Spark(from, speed, System.currentTimeMillis(), life, color, size, shape));
    }

    private static double spread(double size) {
        return (RANDOM.nextDouble() - 0.5) * size;
    }

    /** Called every tick while Atmosphere is on. */
    public static void atmosphere(Vec3d center, int kind, int amount) {
        for (int i = 0; i < new int[]{2, 5, 12}[amount]; i++) {
            Vec3d at = center.add(spread(22), RANDOM.nextDouble() * 6, spread(22));
            Vec3d drift = new Vec3d(spread(0.4), spread(0.3), spread(0.4));
            long life = 3000 + RANDOM.nextInt(2000);
            switch (kind) {
                case 1 -> add(at.add(0, 2, 0), new Vec3d(spread(0.6), -0.6, spread(0.6)), life, 0xFF9FC7, 0.07f, PETAL);
                case 2 -> add(at.add(0, 2, 0), new Vec3d(spread(0.2), -0.35, spread(0.2)), life, 0xB8C0CC, 0.045f, DIAMOND);
                case 3 -> add(at, drift, life, 0xFFFFFF, 0.09f, STAR);
                case 4 -> add(at, drift.add(0, 0.25, 0), life, 0xFF5C85, 0.09f, HEART);
                case 5 -> add(at, new Vec3d(spread(0.2), 0.5, spread(0.2)), life, 0x9FD8FF, 0.07f, BUBBLE);
                case 6 -> add(at, drift, life, Config.rgb(), 0.06f, DIAMOND);
                default -> add(at, drift, life, 0xD8FF6A, 0.055f, DIAMOND);
            }
        }
    }

    /** Snow falls only where the sky is open and disappears when it reaches the ground. */
    public static void snow(World world, Vec3d center, int amount) {
        for (int i = 0; i < new int[]{5, 12, 24}[amount]; i++) {
            double x = center.x + spread(56);
            double z = center.z + spread(56);
            if (Weather.blocked(world, (int) Math.floor(x), (int) Math.floor(z))) continue;
            double y = center.y + 5 + RANDOM.nextDouble() * 6;
            double floor = world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            double speed = 1.1 + RANDOM.nextDouble() * 0.6;
            long life = (long) (Math.min(y - floor, 12) / speed * 1000);
            if (life <= 0) continue;
            add(new Vec3d(x, y, z), new Vec3d(spread(0.2), -speed, spread(0.2)), life, 0xF4F9FF,
                    0.035f + RANDOM.nextFloat() * 0.035f, FLAKE);
        }
    }

    public static void trail(Vec3d feet) {
        for (int i = 0; i < 3; i++) {
            add(feet.add(spread(0.4), 0.1 + RANDOM.nextDouble() * 0.9, spread(0.4)), new Vec3d(0, 0.15, 0),
                    500 + RANDOM.nextInt(400), Config.rgb(), 0.06f, STAR);
        }
    }

    /** Effect at the place where a target has died. */
    public static void kill(Vec3d feet, int kind) {
        int color = Config.rgb();
        switch (kind) {
            case 1 -> {
                // Lightning: a jagged column of bright points.
                double x = 0, z = 0;
                for (int i = 0; i < 90; i++) {
                    if (i % 6 == 0) {
                        x += spread(0.6);
                        z += spread(0.6);
                    }
                    add(feet.add(x, i * 0.12, z), Vec3d.ZERO, 500 + RANDOM.nextInt(300), i % 3 == 0 ? 0xFFFFFF : color, 0.1f, DIAMOND);
                }
            }
            case 2 -> {
                for (int i = 0; i < 70; i++) {
                    double a = i * 0.45;
                    double up = i * 0.035;
                    add(feet.add(Math.cos(a) * 0.5, up, Math.sin(a) * 0.5), new Vec3d(0, 0.9, 0), 900 + i * 18, color, 0.07f, DIAMOND);
                }
            }
            case 3 -> {
                for (int i = 0; i < 30; i++) {
                    add(feet.add(spread(0.8), 0.5 + spread(1), spread(0.8)), new Vec3d(spread(1.2), 0.6 + spread(0.6), spread(1.2)),
                            1400, 0xFF5C85, 0.12f, HEART);
                }
            }
            default -> {
                for (int i = 0; i < 110; i++) {
                    Vec3d way = new Vec3d(spread(2), spread(2), spread(2)).normalize().multiply(2 + RANDOM.nextDouble() * 2);
                    add(feet.add(0, 1, 0), way, 700 + RANDOM.nextInt(500), i % 4 == 0 ? 0xFFFFFF : color, 0.08f, STAR);
                }
            }
        }
    }

    public static void render(VertexConsumer quads, MatrixStack.Entry entry, Vec3d eye) {
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw());
        double pitch = Math.toRadians(camera.getPitch());
        // Flat shapes are turned to face the camera.
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));

        Vec3d forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        long now = System.currentTimeMillis();
        LIST.removeIf(s -> now - s.start > s.life);
        for (Spark s : LIST) {
            float age = (now - s.start) / (float) s.life;
            int alpha = (int) (255 * Math.min(1, Math.min(age * 6, (1 - age) * 3)));
            if (alpha <= 4) continue;
            int color = alpha << 24 | s.color;
            Vec3d c = s.at((now - s.start) / 1000.0).subtract(eye);
            // Nothing behind the camera is worth drawing.
            if (c.dotProduct(forward) < 0) continue;
            Vec3d r = right.multiply(s.size);
            Vec3d u = up.multiply(s.size);
            switch (s.shape) {
                case PETAL -> quad(quads, entry, c.add(r), c.add(u.multiply(0.5)), c.subtract(r), c.subtract(u.multiply(0.5)), color);
                case STAR -> {
                    quad(quads, entry, c.add(r), c.add(u.multiply(0.2)), c.subtract(r), c.subtract(u.multiply(0.2)), color);
                    quad(quads, entry, c.add(r.multiply(0.2)), c.add(u), c.subtract(r.multiply(0.2)), c.subtract(u), color);
                }
                case HEART -> {
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3d half = c.add(r.multiply(side * 0.5)).add(u.multiply(0.35));
                        quad(quads, entry, half.add(r.multiply(0.55)), half.add(u.multiply(0.55)),
                                half.subtract(r.multiply(0.55)), half.subtract(u.multiply(0.55)), color);
                    }
                    quad(quads, entry, c.add(r).add(u.multiply(0.3)), c.add(u.multiply(0.6)), c.subtract(r).add(u.multiply(0.3)),
                            c.subtract(u.multiply(0.8)), color);
                }
                case BUBBLE -> {
                    Vec3d[] outer = {c.add(r), c.add(u), c.subtract(r), c.subtract(u)};
                    for (int i = 0; i < 4; i++) {
                        Vec3d a = outer[i];
                        Vec3d b = outer[(i + 1) % 4];
                        quad(quads, entry, a, b, c.add(b.subtract(c).multiply(0.65)), c.add(a.subtract(c).multiply(0.65)), color);
                    }
                }
                case FLAKE -> {
                    // Three thin crossed stripes make a six pointed flake.
                    for (int arm = 0; arm < 3; arm++) {
                        double a = Math.PI * arm / 3;
                        Vec3d along = r.multiply(Math.cos(a)).add(u.multiply(Math.sin(a)));
                        Vec3d across = r.multiply(-Math.sin(a) * 0.18).add(u.multiply(Math.cos(a) * 0.18));
                        quad(quads, entry, c.add(along).add(across), c.subtract(along).add(across),
                                c.subtract(along).subtract(across), c.add(along).subtract(across), color);
                    }
                }
                default -> quad(quads, entry, c.add(r), c.add(u), c.subtract(r), c.subtract(u), color);
            }
        }
    }

    static void quad(VertexConsumer quads, MatrixStack.Entry entry, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        for (Vec3d v : new Vec3d[]{a, b, c, d}) {
            quads.vertex(entry, (float) v.x, (float) v.y, (float) v.z).color(color);
        }
    }
}
