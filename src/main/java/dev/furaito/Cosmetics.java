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
 * Hats, glasses and backpacks made of small boxes. They are seen only by the player who wears them,
 * in third person.
 */
public final class Cosmetics {
    /** The player model is drawn a bit smaller than the block units used here. */
    private static final double SCALE = 0.9375;
    private static final int DARK = 0x1B1F2A;
    private static final int GOLD = 0xF2C14E;

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || player.isInvisible() || client.options.getPerspective().isFirstPerson()) return;
        if (!Module.HAT.enabled && !Module.GLASSES.enabled && !Module.BACKPACK.enabled
                && !Module.CAPE.enabled && !Module.SHOULDER.enabled) return;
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

        if (Module.HAT.enabled) hat(head, color(Module.HAT.setting(1)));
        if (Module.GLASSES.enabled) glasses(head, color(Module.GLASSES.setting(0)));
        if (Module.CAPE.enabled) cape(body, color(Module.CAPE.setting(0)));
        if (Module.SHOULDER.enabled) shoulder(body, color(Module.SHOULDER.setting(1)));
        if (Module.BACKPACK.enabled) {
            int color = color(Module.BACKPACK.setting(1));
            if (Module.BACKPACK.setting(0) == 0) backpack(body, color);
            else wings(body, color);
        }
    }

    private static int color(int option) {
        return switch (option) {
            case 1 -> DARK;
            case 2 -> 0xEEF4FB;
            case 3 -> 0xE0455A;
            case 4 -> GOLD;
            default -> Config.COLORS[Config.color];
        };
    }

    private static void hat(Model m, int color) {
        switch (Module.HAT.setting(0)) {
            case 1 -> {
                m.box(-0.28, 0.52, 0.25, 0.28, 0.62, 0.28, color);
                m.box(-0.28, 0.52, -0.28, 0.28, 0.62, -0.25, color);
                m.box(-0.28, 0.52, -0.25, -0.25, 0.62, 0.25, color);
                m.box(0.25, 0.52, -0.25, 0.28, 0.62, 0.25, color);
                for (double x = -0.28; x <= 0.23; x += 0.2475) {
                    for (double z = -0.28; z <= 0.23; z += 0.2475) {
                        if (Math.abs(x + 0.03) > 0.1 || Math.abs(z + 0.03) > 0.1) m.box(x, 0.62, z, x + 0.06, 0.74, z + 0.06, color);
                    }
                }
            }
            case 2 -> {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    double x = Math.cos(a) * 0.27;
                    double z = Math.sin(a) * 0.27;
                    m.box(x - 0.035, 0.72, z - 0.035, x + 0.035, 0.76, z + 0.035, color);
                }
            }
            case 3 -> {
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.18 - 0.08, 0.5, -0.05, side * 0.18 + 0.08, 0.68, 0.05, color);
                    m.box(side * 0.18 - 0.04, 0.68, -0.05, side * 0.18 + 0.04, 0.76, 0.05, color);
                    m.box(side * 0.18 - 0.04, 0.53, 0.05, side * 0.18 + 0.04, 0.65, 0.06, 0xFF9FBF);
                }
            }
            default -> {
                m.box(-0.36, 0.53, -0.36, 0.36, 0.57, 0.36, DARK);
                m.box(-0.23, 0.57, -0.23, 0.23, 0.92, 0.23, DARK);
                m.box(-0.24, 0.58, -0.24, 0.24, 0.66, 0.24, color);
            }
        }
    }

    private static void glasses(Model m, int color) {
        // Middle of the eyes, moved by the "height" option.
        double y = 0.225 + (Module.GLASSES.setting(2) - 4) * 0.02;
        int style = Module.GLASSES.setting(1);
        for (int side = -1; side <= 1; side += 2) {
            if (style == 2 && side < 0) continue;
            double x = side * 0.12;
            if (style == 1) {
                m.box(x - 0.09, y - 0.055, 0.285, x + 0.09, y + 0.055, 0.3, color);
            } else {
                m.box(x - 0.09, y + 0.04, 0.285, x + 0.09, y + 0.06, 0.3, color);
                m.box(x - 0.09, y - 0.06, 0.285, x + 0.09, y - 0.04, 0.3, color);
                m.box(x - 0.09, y - 0.04, 0.285, x - 0.07, y + 0.04, 0.3, color);
                m.box(x + 0.07, y - 0.04, 0.285, x + 0.09, y + 0.04, 0.3, color);
            }
            if (style == 2) {
                m.box(x + 0.08, y - 0.22, 0.285, x + 0.095, y - 0.05, 0.3, GOLD);
            } else {
                // Temple from the lens back to the ear.
                m.box(side * 0.285 - 0.01, y + 0.02, -0.02, side * 0.285 + 0.01, y + 0.05, 0.3, color);
                m.box(side * 0.245 - 0.045, y + 0.02, 0.285, side * 0.245 + 0.045, y + 0.05, 0.3, color);
            }
        }
        if (style != 2) m.box(-0.035, y + 0.02, 0.285, 0.035, y + 0.045, 0.3, color);
    }

    private static void cape(Model m, int color) {
        // The faster the player runs, the more the cape lifts.
        double lift = 0.008 + Math.min(Effects.speed / 6, 1) * 0.07;
        for (int i = 0; i < 8; i++) {
            double top = 1.42 - i * 0.11;
            double z = -0.16 - i * lift;
            m.box(-0.26, top - 0.115, z - 0.025, 0.26, top, z, color);
        }
    }

    private static void shoulder(Model m, int color) {
        double bob = Math.sin(System.currentTimeMillis() % 1_000_000L * 0.005) * 0.03;
        if (Module.SHOULDER.setting(0) == 0) {
            m.box(0.27, 1.5, -0.08, 0.41, 1.66, 0.06, color);
            m.box(0.28, 1.66, -0.03, 0.40, 1.77, 0.09, color);
            m.box(0.32, 1.69, 0.09, 0.36, 1.73, 0.15, GOLD);
            m.box(0.29, 1.73, 0.09, 0.31, 1.75, 0.095, DARK);
            m.box(0.37, 1.73, 0.09, 0.39, 1.75, 0.095, DARK);
            m.box(0.31, 1.46, -0.16, 0.37, 1.54, -0.08, DARK);
        } else {
            double y = 1.85 + bob;
            m.box(0.48, y, -0.08, 0.64, y + 0.12, 0.08, color);
            m.box(0.53, y + 0.03, 0.08, 0.59, y + 0.09, 0.095, 0xE0455A);
            m.box(0.43, y + 0.14, -0.02, 0.69, y + 0.155, 0.02, DARK);
        }
    }

    private static void backpack(Model m, int color) {
        m.box(-0.22, 0.82, -0.36, 0.22, 1.38, -0.14, color);
        m.box(-0.23, 1.28, -0.38, 0.23, 1.41, -0.14, DARK);
        m.box(-0.15, 0.88, -0.42, 0.15, 1.08, -0.36, DARK);
        m.box(-0.03, 1.22, -0.40, 0.03, 1.3, -0.38, GOLD);
    }

    private static void wings(Model m, int color) {
        double flap = 1 + Math.sin(System.currentTimeMillis() % 1_000_000L * 0.004);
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

    /** Boxes in the coordinates of a body part: x to the side, y up, z forward. */
    private record Model(VertexConsumer buffer, MatrixStack.Entry entry, Vec3d pivot, float yaw, float pitch) {
        void box(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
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
