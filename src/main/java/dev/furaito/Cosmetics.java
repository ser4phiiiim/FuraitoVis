package dev.furaito;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Hats, glasses, backpacks, capes and shoulder pets made of small boxes. They are seen only by the
 * player who wears them, in third person. The same boxes are used for the previews in the menu.
 */
public final class Cosmetics {
    /** The player model is drawn a bit smaller than the block units used here. */
    private static final double SCALE = 0.9375;
    private static final int DARK = 0x1B1F2A;
    private static final int GOLD = 0xF2C14E;
    private static final int RED = 0xE0455A;
    private static final int WHITE = 0xEEF4FB;

    /** Receives boxes in the coordinates of a body part: x to the right of the player, y up, z forward. */
    public interface Sink {
        void box(double x1, double y1, double z1, double x2, double y2, double z2, int color);
    }

    /** Index of the module's setting that holds the chosen type. */
    public static int typeSetting(Module module) {
        return module == Module.GLASSES || module == Module.CAPE ? 1 : 0;
    }

    private static int colorSetting(Module module) {
        return module == Module.GLASSES || module == Module.CAPE ? 0 : 1;
    }

    public static boolean onHead(Module module) {
        return module == Module.HAT || module == Module.GLASSES;
    }

    public static void build(Module module, int type, Sink m) {
        int color = color(module.setting(colorSetting(module)));
        switch (module) {
            case HAT -> hat(m, type, color);
            case GLASSES -> glasses(m, type, color);
            case BACKPACK -> back(m, type, color);
            case CAPE -> cape(m, type, color);
            case SHOULDER -> shoulder(m, type, color);
            default -> { }
        }
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || player.isInvisible() || client.options.getPerspective().isFirstPerson()) return;
        // Swimming, gliding and sleeping turn the whole model, the boxes would not follow.
        if (player.getPose() != EntityPose.STANDING && player.getPose() != EntityPose.CROUCHING) return;

        float tick = client.getRenderTickCounter().getTickProgress(false);
        Vec3d feet = player.getLerpedPos(tick).subtract(context.worldState().cameraRenderState.pos);
        double sneak = player.getPose() == EntityPose.CROUCHING ? 0.3 : 0;
        float bodyYaw = MathHelper.lerpAngleDegrees(tick, player.lastBodyYaw, player.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(tick, player.lastHeadYaw, player.headYaw);

        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        MatrixStack.Entry entry = context.matrices().peek();
        Model head = new Model(buffer, entry, feet.add(0, 1.5 * SCALE - sneak, 0), headYaw, player.getPitch(tick));
        Model body = new Model(buffer, entry, feet.add(0, -sneak * 0.7, 0), bodyYaw, 0);

        for (Module module : Module.values()) {
            if (module.tab != Module.Tab.COSMETICS || !module.enabled) continue;
            build(module, module.setting(typeSetting(module)), onHead(module) ? head : body);
        }
    }

    private static int color(int option) {
        return switch (option) {
            case 1 -> DARK;
            case 2 -> WHITE;
            case 3 -> RED;
            case 4 -> GOLD;
            default -> Config.COLORS[Config.color];
        };
    }

    private static double time(double speed) {
        return System.currentTimeMillis() % 1_000_000L * speed;
    }

    private static void hat(Sink m, int type, int color) {
        switch (type) {
            case 1 -> { // crown
                m.box(-0.28, 0.52, 0.25, 0.28, 0.62, 0.28, color);
                m.box(-0.28, 0.52, -0.28, 0.28, 0.62, -0.25, color);
                m.box(-0.28, 0.52, -0.25, -0.25, 0.62, 0.25, color);
                m.box(0.25, 0.52, -0.25, 0.28, 0.62, 0.25, color);
                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 3; j++) {
                        if (i == 1 && j == 1) continue;
                        double x = -0.28 + i * 0.25;
                        double z = -0.28 + j * 0.25;
                        m.box(x, 0.62, z, x + 0.06, 0.74, z + 0.06, color);
                    }
                }
            }
            case 2 -> { // halo
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    double x = Math.cos(a) * 0.27;
                    double z = Math.sin(a) * 0.27;
                    m.box(x - 0.035, 0.72, z - 0.035, x + 0.035, 0.76, z + 0.035, color);
                }
            }
            case 3 -> { // cat ears
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.18 - 0.08, 0.5, -0.05, side * 0.18 + 0.08, 0.68, 0.05, color);
                    m.box(side * 0.18 - 0.04, 0.68, -0.05, side * 0.18 + 0.04, 0.76, 0.05, color);
                    m.box(side * 0.18 - 0.04, 0.53, 0.05, side * 0.18 + 0.04, 0.65, 0.06, 0xFF9FBF);
                }
            }
            case 4 -> { // witch hat
                m.box(-0.4, 0.53, -0.4, 0.4, 0.57, 0.4, color);
                for (int i = 0; i < 5; i++) {
                    double half = 0.24 - i * 0.045;
                    double shift = -i * i * 0.008;
                    m.box(-half, 0.57 + i * 0.1, shift - half, half, 0.67 + i * 0.1, shift + half, color);
                }
                m.box(-0.25, 0.58, -0.25, 0.25, 0.64, 0.25, GOLD);
            }
            case 5 -> { // santa hat
                m.box(-0.29, 0.5, -0.29, 0.29, 0.6, 0.29, WHITE);
                m.box(-0.23, 0.6, -0.23, 0.23, 0.74, 0.23, RED);
                m.box(-0.12, 0.74, -0.18, 0.2, 0.84, 0.14, RED);
                m.box(0.1, 0.78, -0.16, 0.34, 0.86, 0.06, RED);
                m.box(0.3, 0.68, -0.11, 0.42, 0.8, 0.01, WHITE);
            }
            case 6 -> { // cap
                m.box(-0.28, 0.5, -0.28, 0.28, 0.62, 0.28, color);
                m.box(-0.2, 0.62, -0.2, 0.2, 0.67, 0.2, color);
                m.box(-0.2, 0.5, 0.28, 0.2, 0.53, 0.46, DARK);
            }
            case 7 -> { // horns
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.2 - 0.06, 0.5, 0.02, side * 0.2 + 0.06, 0.62, 0.14, color);
                    m.box(side * 0.27 - 0.045, 0.6, 0.035, side * 0.27 + 0.045, 0.72, 0.125, color);
                    m.box(side * 0.31 - 0.025, 0.72, 0.055, side * 0.31 + 0.025, 0.82, 0.105, color);
                }
            }
            case 8 -> { // headphones
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.31 - 0.04, 0.13, -0.11, side * 0.31 + 0.04, 0.34, 0.11, color);
                    m.box(side * 0.3 - 0.025, 0.34, -0.03, side * 0.3 + 0.025, 0.55, 0.03, DARK);
                }
                m.box(-0.3, 0.53, -0.03, 0.3, 0.58, 0.03, DARK);
            }
            default -> { // top hat
                m.box(-0.36, 0.53, -0.36, 0.36, 0.57, 0.36, DARK);
                m.box(-0.23, 0.57, -0.23, 0.23, 0.92, 0.23, DARK);
                m.box(-0.24, 0.58, -0.24, 0.24, 0.66, 0.24, color);
            }
        }
    }

    private static void glasses(Sink m, int type, int color) {
        // Middle of the eyes, moved by the "height" option.
        double y = 0.225 + (Module.GLASSES.setting(2) - 4) * 0.02;
        if (type == 4) { // visor
            m.box(-0.29, y - 0.05, 0.285, 0.29, y + 0.06, 0.31, color);
            m.box(-0.29, y - 0.01, 0.31, 0.29, y + 0.01, 0.315, WHITE);
            return;
        }
        if (type == 5) { // eye patch
            m.box(0.04, y - 0.06, 0.285, 0.2, y + 0.06, 0.3, DARK);
            m.box(-0.285, y + 0.06, 0.285, 0.285, y + 0.08, 0.295, DARK);
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            if (type == 2 && side < 0) continue;
            double x = side * 0.12;
            if (type == 1) {
                m.box(x - 0.09, y - 0.055, 0.285, x + 0.09, y + 0.055, 0.3, color);
            } else if (type == 3) { // 3D glasses: red and blue lenses in a white frame
                m.box(x - 0.1, y - 0.065, 0.28, x + 0.1, y + 0.065, 0.29, WHITE);
                m.box(x - 0.075, y - 0.04, 0.29, x + 0.075, y + 0.04, 0.3, side < 0 ? 0x3A7BFF : RED);
            } else {
                m.box(x - 0.09, y + 0.04, 0.285, x + 0.09, y + 0.06, 0.3, color);
                m.box(x - 0.09, y - 0.06, 0.285, x + 0.09, y - 0.04, 0.3, color);
                m.box(x - 0.09, y - 0.04, 0.285, x - 0.07, y + 0.04, 0.3, color);
                m.box(x + 0.07, y - 0.04, 0.285, x + 0.09, y + 0.04, 0.3, color);
            }
            if (type == 2) {
                m.box(x + 0.08, y - 0.22, 0.285, x + 0.095, y - 0.05, 0.3, GOLD);
            } else {
                // Temple from the lens back to the ear.
                int frame = type == 3 ? WHITE : color;
                m.box(side * 0.285 - 0.01, y + 0.02, -0.02, side * 0.285 + 0.01, y + 0.05, 0.3, frame);
                m.box(side * 0.245 - 0.045, y + 0.02, 0.285, side * 0.245 + 0.045, y + 0.05, 0.3, frame);
            }
        }
        if (type != 2) m.box(-0.035, y + 0.02, 0.285, 0.035, y + 0.045, 0.3, type == 3 ? WHITE : color);
    }

    private static void back(Sink m, int type, int color) {
        switch (type) {
            case 1 -> { // wings
                double flap = 1 + Math.sin(time(0.004));
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 6; i++) {
                        double from = side * (0.06 + i * 0.13);
                        double to = side * (0.06 + (i + 1) * 0.13);
                        double z = -0.18 - i * 0.045 * flap;
                        double top = 1.4 + Math.min(i, 3) * 0.09;
                        double bottom = 0.95 + i * 0.08 - (i % 2) * 0.1;
                        m.box(Math.min(from, to), bottom, z - 0.03, Math.max(from, to), top, z, color);
                    }
                }
            }
            case 2 -> { // katana across the back
                for (int i = 0; i < 11; i++) {
                    double x = -0.32 + i * 0.06;
                    double y = 0.68 + i * 0.08;
                    m.box(x, y, -0.2, x + 0.08, y + 0.1, -0.15, i < 8 ? color : DARK);
                }
                m.box(0.12, 1.3, -0.23, 0.26, 1.36, -0.12, GOLD);
            }
            case 3 -> { // butterfly wings
                double flap = 1 + Math.sin(time(0.006));
                for (int side = -1; side <= 1; side += 2) {
                    double[][] parts = {{0.05, 0.3, 1.2, 1.5}, {0.3, 0.55, 1.25, 1.68}, {0.55, 0.72, 1.38, 1.62},
                            {0.05, 0.25, 0.9, 1.18}, {0.25, 0.45, 0.75, 1.1}};
                    for (double[] p : parts) {
                        double z = -0.17 - p[0] * 0.25 * flap;
                        m.box(Math.min(side * p[0], side * p[1]), p[2], z - 0.025,
                                Math.max(side * p[0], side * p[1]), p[3], z, color);
                    }
                    double z = -0.175 - 0.4 * 0.25 * flap - 0.03;
                    m.box(side * 0.42 - 0.05, 1.42, z - 0.01, side * 0.42 + 0.05, 1.52, z, WHITE);
                }
            }
            case 4 -> { // jetpack with flames
                double flicker = Math.abs(Math.sin(time(0.02))) * 0.12;
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.12 - 0.09, 0.9, -0.34, side * 0.12 + 0.09, 1.36, -0.15, color);
                    m.box(side * 0.12 - 0.06, 1.36, -0.31, side * 0.12 + 0.06, 1.43, -0.18, DARK);
                    m.box(side * 0.12 - 0.06, 0.82, -0.31, side * 0.12 + 0.06, 0.9, -0.18, DARK);
                    m.box(side * 0.12 - 0.045, 0.66 - flicker, -0.29, side * 0.12 + 0.045, 0.82, -0.2, 0xFF8A2A);
                    m.box(side * 0.12 - 0.025, 0.72 - flicker / 2, -0.3, side * 0.12 + 0.025, 0.82, -0.29, GOLD);
                }
            }
            case 5 -> { // shield
                m.box(-0.24, 0.98, -0.2, 0.24, 1.42, -0.15, color);
                m.box(-0.18, 0.88, -0.2, 0.18, 0.98, -0.15, color);
                m.box(-0.09, 0.8, -0.2, 0.09, 0.88, -0.15, color);
                m.box(-0.035, 0.9, -0.22, 0.035, 1.36, -0.2, WHITE);
                m.box(-0.18, 1.17, -0.22, 0.18, 1.24, -0.2, WHITE);
            }
            default -> { // backpack
                m.box(-0.22, 0.82, -0.36, 0.22, 1.38, -0.14, color);
                m.box(-0.23, 1.28, -0.38, 0.23, 1.41, -0.14, DARK);
                m.box(-0.15, 0.88, -0.42, 0.15, 1.08, -0.36, DARK);
                m.box(-0.03, 1.22, -0.40, 0.03, 1.3, -0.38, GOLD);
            }
        }
    }

    private static void cape(Sink m, int type, int color) {
        // The faster the player runs, the more the cape lifts.
        double lift = 0.008 + Math.min(Effects.speed / 6, 1) * 0.07;
        for (int i = 0; i < 8; i++) {
            double top = 1.42 - i * 0.11;
            double z = -0.16 - i * lift;
            int stripe = type == 1 && i % 2 == 1 ? WHITE : color;
            // The torn cape gets shorter towards the sides at the bottom.
            double half = type == 3 && i > 5 ? 0.26 - (i - 5) * 0.09 : 0.26;
            m.box(-half, top - 0.115, z - 0.025, half, top, z, stripe);
        }
        if (type == 2) { // paper plane emblem
            for (int i = 0; i < 4; i++) {
                double z = -0.19 - (i + 2) * lift;
                m.box(-0.14 + i * 0.035, 1.16 - i * 0.05, z - 0.005, 0.14 - i * 0.035, 1.21 - i * 0.05, z, WHITE);
            }
        }
    }

    private static void shoulder(Sink m, int type, int color) {
        double bob = Math.sin(time(0.005)) * 0.03;
        switch (type) {
            case 1 -> { // drone
                double y = 1.85 + bob;
                m.box(0.48, y, -0.08, 0.64, y + 0.12, 0.08, color);
                m.box(0.53, y + 0.03, 0.08, 0.59, y + 0.09, 0.095, RED);
                m.box(0.43, y + 0.14, -0.02, 0.69, y + 0.155, 0.02, DARK);
            }
            case 2 -> { // kitten
                m.box(0.27, 1.5, -0.1, 0.41, 1.62, 0.06, color);
                m.box(0.26, 1.6, 0.0, 0.42, 1.74, 0.13, color);
                m.box(0.27, 1.74, 0.04, 0.31, 1.79, 0.08, color);
                m.box(0.37, 1.74, 0.04, 0.41, 1.79, 0.08, color);
                m.box(0.29, 1.66, 0.13, 0.32, 1.69, 0.135, DARK);
                m.box(0.36, 1.66, 0.13, 0.39, 1.69, 0.135, DARK);
                m.box(0.32, 1.5, -0.14, 0.36, 1.68 + bob, -0.1, color);
            }
            case 3 -> { // slime
                double squash = bob;
                m.box(0.25 - squash, 1.5, -0.09 - squash, 0.43 + squash, 1.66 - squash, 0.09 + squash, color);
                m.box(0.28, 1.58, 0.095 + squash, 0.31, 1.61, 0.1 + squash, DARK);
                m.box(0.37, 1.58, 0.095 + squash, 0.40, 1.61, 0.1 + squash, DARK);
            }
            default -> { // bird
                m.box(0.27, 1.5, -0.08, 0.41, 1.66, 0.06, color);
                m.box(0.28, 1.66, -0.03, 0.40, 1.77, 0.09, color);
                m.box(0.32, 1.69, 0.09, 0.36, 1.73, 0.15, GOLD);
                m.box(0.29, 1.73, 0.09, 0.31, 1.75, 0.095, DARK);
                m.box(0.37, 1.73, 0.09, 0.39, 1.75, 0.095, DARK);
                m.box(0.31, 1.46, -0.16, 0.37, 1.54, -0.08, DARK);
            }
        }
    }

    /** Boxes placed in the world on a body part. */
    private record Model(VertexConsumer buffer, MatrixStack.Entry entry, Vec3d pivot, float yaw, float pitch)
            implements Sink {
        @Override
        public void box(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
            double[][] p = {
                    {x1, y1, z1}, {x2, y1, z1}, {x2, y2, z1}, {x1, y2, z1},
                    {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2}
            };
            // Each face gets its own shade, otherwise the box looks flat.
            face(p, 0, 1, 2, 3, color, 0.75);
            face(p, 5, 4, 7, 6, color, 0.9);
            face(p, 4, 0, 3, 7, color, 0.65);
            face(p, 1, 5, 6, 2, color, 0.65);
            face(p, 3, 2, 6, 7, color, 1.0);
            face(p, 4, 5, 1, 0, color, 0.5);
        }

        private void face(double[][] p, int a, int b, int c, int d, int color, double shade) {
            int argb = 0xFF000000 | (int) ((color >> 16 & 255) * shade) << 16
                    | (int) ((color >> 8 & 255) * shade) << 8 | (int) ((color & 255) * shade);
            for (int i : new int[]{a, b, c, d}) vertex(p[i], argb);
        }

        private void vertex(double[] local, int color) {
            double tilt = Math.toRadians(pitch);
            double lx = local[0] * SCALE;
            double ly = local[1] * SCALE;
            double lz = local[2] * SCALE;
            double y = ly * Math.cos(tilt) - lz * Math.sin(tilt);
            double z = ly * Math.sin(tilt) + lz * Math.cos(tilt);
            double turn = Math.toRadians(yaw);
            double wx = pivot.x - Math.cos(turn) * lx - Math.sin(turn) * z;
            double wz = pivot.z - Math.sin(turn) * lx + Math.cos(turn) * z;
            buffer.vertex(entry, (float) wx, (float) (pivot.y + y), (float) wz).color(color);
        }
    }
}
