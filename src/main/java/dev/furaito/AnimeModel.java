package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Original characters made of boxes that replace the own player model in third person. */
public final class AnimeModel {
    private static final int SKIN = 0xFFDFCB;
    private static final int WHITE = 0xFFFFFF;
    private static final int LINE = 0x2A2030;

    private record Look(int hair, int eyes, int top, int skirt, int ribbon, int socks, int shoes,
                        int sleeve, int hand, int thigh) {
        /** A character with bare arms and legs. */
        Look(int hair, int eyes, int top, int skirt, int ribbon, int socks, int shoes) {
            this(hair, eyes, top, skirt, ribbon, socks, shoes, SKIN, SKIN, SKIN);
        }
    }

    // The order is the order of the module setting.
    private static final int SAKURA = 0, YUKI = 1, NEKO = 2, MAID = 3, KITSUNE = 4, WITCH = 5,
            DEMON = 6, ANGEL = 7, NINJA = 8, ROBOT = 9, PANDA = 10;

    private static final Look[] LOOKS = {
            new Look(0xFF9EC4, 0x3FB68B, 0xF7F3F7, 0x3B3A68, 0xE8506E, 0x2A2A3A, 0x6B3B3B),
            new Look(0xE9EEF8, 0x4A8CFF, 0x2E3550, 0x9FB4E8, 0x4A8CFF, 0xF2F4FA, 0x2E3550),
            new Look(0x2B2433, 0xF2B134, 0x1F1C26, 0xC0364F, 0xF2B134, 0x1F1C26, 0x141218),
            new Look(0x7A4B32, 0x8A5A3A, 0x23202B, 0x23202B, 0xF4F4F8, 0xF4F4F8, 0x141218),
            new Look(0xF5933C, 0xD63B3B, 0xF7F3EE, 0xC8323C, 0xC8323C, 0xF4F4F8, 0x5A2A22),
            new Look(0x8B5BD6, 0x5BE38A, 0x2A2140, 0x3A2D5C, 0xF2C14E, 0x2A2140, 0x1A1428),
            new Look(0xC0283C, 0xFF4040, 0x1B1820, 0x2E2833, 0x8E1F30, 0x1B1820, 0x0E0C12),
            new Look(0xFFE39A, 0x4AB8FF, 0xFAFAFF, 0xEDEFFF, 0xF2C14E, 0xFAFAFF, 0xF2C14E),
            new Look(0x2A2A32, 0x6FD3FF, 0x262A36, 0x262A36, 0xD13B45, 0x1A1D26, 0x14161C,
                    0x262A36, SKIN, 0x262A36),
            new Look(0xC9D2DE, 0x4FF0E0, 0xB8C2D0, 0xB8C2D0, 0x4FF0E0, 0x8C96A8, 0x5A6274,
                    0x8C96A8, 0x5A6274, 0x8C96A8),
            new Look(0xF4F4F4, 0x3A2A22, 0xF4F4F4, 0xF4F4F4, 0x6FCB6B, 0x26242A, 0x26242A,
                    0x26242A, 0x26242A, 0x26242A)};

    /** The character being drawn now; set before the parts of a player are built. */
    private static int current;

    private static int kind() {
        return current;
    }

    /** Character of a player, -1 for the ordinary skin. */
    static int of(AbstractClientPlayerEntity player) {
        if (player.isInvisible() || player.getPose() != EntityPose.STANDING && player.getPose() != EntityPose.CROUCHING) return -1;
        if (player == MinecraftClient.getInstance().player) return Module.ANIME_MODEL.enabled ? Module.ANIME_MODEL.setting(0) : -1;
        if (!Cloud.enabled()) return -1;
        Cloud.Look look = Cloud.look(player.getName().getString());
        return look == null || look.model() >= LOOKS.length ? -1 : look.model();
    }

    static void use(int kind) {
        current = kind;
    }

    /** True when the ordinary model of this entity has to be hidden. */
    public static boolean replaces(int entityId) {
        MinecraftClient client = MinecraftClient.getInstance();
        // The inventory keeps the ordinary model: ours is drawn only in the world.
        return client.world != null && !(client.currentScreen instanceof HandledScreen<?>)
                && client.world.getEntityById(entityId) instanceof AbstractClientPlayerEntity player && of(player) >= 0;
    }

    /** How far an arm is turned forward (negative) or back, in degrees. */
    static float armPitch(AbstractClientPlayerEntity player, float tick, boolean right) {
        float walk = player.limbAnimator.getAnimationProgress(tick);
        double amount = Math.min(1, player.limbAnimator.getAmplitude(tick));
        double pitch = (right ? 1 : -1) * Math.cos(walk * 0.6662) * 44 * amount;
        boolean main = (player.getMainArm() == Arm.RIGHT) == right;
        // An arm with something in it is held a little forward, the main one also swings on hits.
        if (!(main ? player.getMainHandStack() : player.getOffHandStack()).isEmpty()) pitch = pitch * 0.5 - 18;
        if (main) pitch -= Math.sin(player.getHandSwingProgress(tick) * Math.PI) * 70;
        return (float) pitch;
    }

    /** Puts what the player holds into the hands of the character. */
    public static void items(PlayerEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        if (MinecraftClient.getInstance().world == null
                || !(MinecraftClient.getInstance().world.getEntityById(state.id) instanceof AbstractClientPlayerEntity player)) return;
        float tick = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
        float bodyYaw = MathHelper.lerpAngleDegrees(tick, player.lastBodyYaw, player.bodyYaw);
        for (int i = 0; i < 2; i++) {
            boolean right = i == 0;
            int side = right ? 1 : -1;
            matrices.push();
            // The game has already lowered a sneaking model a bit, ours goes lower.
            if (player.getPose() == EntityPose.CROUCHING) matrices.translate(0, -0.175, 0);
            // The same space the ordinary player model is drawn in: y down, origin at the neck.
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - bodyYaw));
            matrices.scale(-0.9375f, -0.9375f, 0.9375f);
            matrices.translate(0, -1.501, 0);
            matrices.translate(-side * 0.27, 1.501 - 1.36, 0);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(armPitch(player, tick, right)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
            matrices.translate(side / 16.0, 0.125, -0.625);
            (right ? state.rightHandItemState : state.leftHandItemState)
                    .render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
            matrices.pop();
        }
    }

    static void head(Cosmetics.Boxes m) {
        int kind = kind();
        Look l = LOOKS[kind];
        if (kind == ROBOT) {
            robotHead(m, l);
            return;
        }
        m.box(-0.25, 0, -0.25, 0.25, 0.5, 0.25, SKIN);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.115;
            m.box(x - 0.065, 0.13, 0.25, x + 0.065, 0.27, 0.253, WHITE);
            m.box(x - 0.045, 0.13, 0.253, x + 0.045, 0.255, 0.256, l.eyes);
            m.box(x - 0.022, 0.155, 0.256, x + 0.022, 0.215, 0.258, LINE);
            m.box(x - 0.035, 0.215, 0.258, x - 0.005, 0.245, 0.26, WHITE);
            m.box(x - 0.075, 0.27, 0.25, x + 0.075, 0.292, 0.262, LINE);
            m.box(side * 0.17 - 0.035, 0.085, 0.25, side * 0.17 + 0.035, 0.11, 0.253, 0xFF9A9A);
        }
        m.box(-0.025, 0.06, 0.25, 0.025, 0.075, 0.253, 0xC45B6A);
        // Hair: cap, back, side locks and a ragged fringe.
        m.box(-0.28, 0.42, -0.29, 0.28, 0.55, 0.28, l.hair);
        m.box(-0.28, -0.02, -0.29, 0.28, 0.42, -0.25, l.hair);
        for (int side = -1; side <= 1; side += 2) {
            m.box(side * 0.265 - 0.02, 0.02, -0.25, side * 0.265 + 0.02, 0.42, 0.06, l.hair);
            m.box(side * 0.245 - 0.03, -0.06, 0.2, side * 0.245 + 0.03, 0.42, 0.275, l.hair);
        }
        double[] fringe = {0.33, 0.37, 0.31, 0.36, 0.4, 0.32, 0.38};
        for (int i = 0; i < fringe.length; i++) {
            m.box(-0.245 + i * 0.07, fringe[i], 0.255, -0.175 + i * 0.07, 0.43, 0.275, l.hair);
        }
        switch (kind) {
            case SAKURA -> {
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.31 - 0.04, 0.34, -0.14, side * 0.31 + 0.04, 0.44, -0.04, l.ribbon);
                    for (int i = 0; i < 6; i++) {
                        double x = side * (0.34 + Math.sin(i * 0.55) * 0.07);
                        double r = 0.075 - i * 0.008;
                        m.box(x - r, 0.3 - i * 0.11, -0.09 - r, x + r, 0.41 - i * 0.11, -0.09 + r, l.hair);
                    }
                }
            }
            case YUKI -> {
                longHair(m, l);
                m.box(0.19, 0.4, 0.27, 0.27, 0.45, 0.29, l.ribbon);
            }
            case NEKO -> {
                ears(m, l.hair, 0.09);
                m.box(-0.03, -0.05, 0.14, 0.03, 0.01, 0.17, l.ribbon);
            }
            case MAID -> {
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.2 - 0.1, 0.44, -0.33, side * 0.2 + 0.1, 0.64, -0.14, l.hair);
                }
                m.box(-0.29, 0.53, 0.03, 0.29, 0.58, 0.11, WHITE);
                for (int i = 0; i < 6; i++) m.box(-0.27 + i * 0.1, 0.58, 0.05, -0.21 + i * 0.1, 0.62, 0.09, WHITE);
            }
            case KITSUNE -> {
                longHair(m, l);
                ears(m, l.hair, 0.13);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.17 - 0.04, 0.73, -0.05, side * 0.17 + 0.04, 0.79, 0.03, WHITE);
                    m.box(side * 0.19 - 0.012, 0.09, 0.254, side * 0.19 + 0.012, 0.19, 0.257, 0xD63B3B);
                }
            }
            case WITCH -> {
                longHair(m, l);
                m.box(-0.42, 0.53, -0.42, 0.42, 0.57, 0.42, l.top);
                m.box(-0.27, 0.57, -0.27, 0.27, 0.65, 0.27, l.ribbon);
                m.box(-0.23, 0.65, -0.23, 0.23, 0.8, 0.23, l.top);
                m.box(-0.15, 0.8, -0.19, 0.15, 0.95, 0.11, l.top);
                m.box(-0.08, 0.95, -0.22, 0.08, 1.07, -0.04, l.top);
                m.box(-0.04, 1.0, -0.34, 0.04, 1.06, -0.22, l.top);
            }
            case DEMON -> {
                longHair(m, l);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.2 - 0.05, 0.55, -0.02, side * 0.2 + 0.05, 0.65, 0.08, 0x241A20);
                    m.box(side * 0.25 - 0.035, 0.65, -0.02, side * 0.25 + 0.035, 0.73, 0.05, 0x241A20);
                    m.box(side * 0.28 - 0.02, 0.73, -0.02, side * 0.28 + 0.02, 0.79, 0.02, l.ribbon);
                }
            }
            case ANGEL -> {
                longHair(m, l);
                for (int i = 0; i < 20; i++) {
                    double a = Math.PI * 2 * i / 20;
                    double x = Math.cos(a) * 0.22;
                    double z = Math.sin(a) * 0.22;
                    m.box(x - 0.035, 0.7, z - 0.035, x + 0.035, 0.74, z + 0.035, 0xFFE066);
                }
            }
            case NINJA -> {
                m.box(-0.256, -0.005, -0.256, 0.256, 0.12, 0.262, l.top);
                m.box(-0.285, 0.34, -0.295, 0.285, 0.42, 0.285, l.ribbon);
                m.box(-0.09, 0.35, 0.285, 0.09, 0.41, 0.292, 0xB8C2D0);
                m.box(-0.1, 0.12, -0.38, -0.03, 0.4, -0.29, l.ribbon);
                for (int i = 0; i < 4; i++) m.box(-0.14 + i * 0.07, 0.55, -0.2, -0.07 + i * 0.07, 0.6 + i % 2 * 0.05, 0.1, l.hair);
            }
            case PANDA -> {
                m.box(-0.31, 0.45, -0.32, 0.31, 0.6, 0.3, WHITE);
                m.box(-0.31, -0.02, -0.32, 0.31, 0.45, -0.25, WHITE);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.29 - 0.025, -0.02, -0.25, side * 0.29 + 0.025, 0.45, 0.28, WHITE);
                    m.box(side * 0.23 - 0.09, 0.6, -0.07, side * 0.23 + 0.09, 0.75, 0.05, 0x26242A);
                    m.box(side * 0.11 - 0.06, 0.48, 0.3, side * 0.11 + 0.06, 0.56, 0.303, 0x26242A);
                }
                m.box(-0.035, 0.46, 0.3, 0.035, 0.5, 0.305, 0x26242A);
            }
            default -> {
            }
        }
    }

    private static void longHair(Cosmetics.Boxes m, Look l) {
        m.box(-0.27, -0.55, -0.3, 0.27, 0.02, -0.22, l.hair);
        m.box(-0.21, -0.68, -0.29, 0.21, -0.55, -0.23, l.hair);
    }

    private static void ears(Cosmetics.Boxes m, int color, double high) {
        for (int side = -1; side <= 1; side += 2) {
            m.box(side * 0.17 - 0.09, 0.55, -0.06, side * 0.17 + 0.09, 0.55 + high, 0.04, color);
            m.box(side * 0.18 - 0.05, 0.55 + high, -0.05, side * 0.18 + 0.05, 0.62 + high, 0.03, color);
            m.box(side * 0.17 - 0.045, 0.55, 0.04, side * 0.17 + 0.045, 0.46 + high + 0.07, 0.045, 0xFF9FBF);
        }
    }

    private static void robotHead(Cosmetics.Boxes m, Look l) {
        m.box(-0.29, 0, -0.27, 0.29, 0.5, 0.25, l.hair);
        m.box(-0.23, 0.08, 0.25, 0.23, 0.41, 0.26, 0x141A24);
        for (int side = -1; side <= 1; side += 2) {
            m.box(side * 0.11 - 0.05, 0.22, 0.26, side * 0.11 + 0.05, 0.34, 0.265, l.eyes);
            m.box(side * 0.32 - 0.04, 0.14, -0.08, side * 0.32 + 0.04, 0.34, 0.08, l.shoes);
        }
        m.box(-0.08, 0.13, 0.26, 0.08, 0.16, 0.265, l.eyes);
        m.box(-0.02, 0.5, -0.02, 0.02, 0.66, 0.02, l.shoes);
        m.box(-0.05, 0.66, -0.05, 0.05, 0.75, 0.05, 0xFF5A5A);
    }

    /** Heights are counted from the feet. */
    static void body(Cosmetics.Boxes m) {
        int kind = kind();
        Look l = LOOKS[kind];
        m.box(-0.06, 1.4, -0.06, 0.06, 1.51, 0.06, kind == ROBOT ? l.shoes : SKIN);
        m.box(-0.2, 1.08, -0.12, 0.2, 1.42, 0.12, l.top);
        m.box(-0.16, 0.9, -0.1, 0.16, 1.08, 0.1, l.top);
        m.box(-0.18, 0.86, -0.12, 0.18, 0.93, 0.12, l.ribbon);
        if (kind >= NINJA) {
            // Trousers instead of a skirt.
            m.box(-0.19, 0.73, -0.12, 0.19, 0.86, 0.12, l.thigh);
        } else {
            m.box(-0.17, 1.32, 0.12, 0.17, 1.42, 0.135, l.skirt);
            m.box(-0.05, 1.22, 0.135, 0.05, 1.33, 0.15, l.ribbon);
            m.box(-0.22, 0.78, -0.15, 0.22, 0.87, 0.15, l.skirt);
            m.box(-0.25, 0.68, -0.18, 0.25, 0.78, 0.18, l.skirt);
        }
        switch (kind) {
            case MAID -> {
                m.box(-0.11, 0.93, 0.101, 0.11, 1.26, 0.135, WHITE);
                m.box(-0.15, 0.7, 0.181, 0.15, 0.9, 0.19, WHITE);
                m.box(-0.14, 0.92, -0.16, 0.14, 1.02, -0.1, WHITE);
            }
            case KITSUNE -> {
                for (int i = 0; i < 7; i++) {
                    double r = 0.07 + Math.sin((i + 1) / 8.0 * Math.PI) * 0.09;
                    double y = 0.84 + i * i * 0.014;
                    double z = -0.2 - i * 0.09;
                    m.box(-r, y - r, z - r, r, y + r, z + r, i > 4 ? WHITE : l.hair);
                }
            }
            case DEMON -> {
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 4; i++) {
                        double from = side * (0.08 + i * 0.13);
                        double to = side * (0.08 + (i + 1) * 0.13);
                        double z = -0.16 - i * 0.05;
                        double top = 1.38 + (i < 3 ? i * 0.09 : 0.12);
                        m.box(Math.min(from, to), 1.12 - i % 2 * 0.1, z - 0.02, Math.max(from, to), top, z, l.ribbon);
                        m.box(Math.min(from, to), top, z - 0.025, Math.max(from, to), top + 0.04, z, 0x241A20);
                    }
                }
                for (int i = 0; i < 6; i++) {
                    double y = 0.8 - Math.sin(i / 5.0 * Math.PI) * 0.22 + i * i * 0.008;
                    m.box(-0.025, y - 0.025, -0.25 - i * 0.09, 0.025, y + 0.025, -0.16 - i * 0.09, 0x241A20);
                }
                m.box(-0.07, 0.95, -0.82, 0.07, 1.06, -0.69, l.ribbon);
            }
            case ANGEL -> {
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 6; i++) {
                        double from = side * (0.07 + i * 0.12);
                        double to = side * (0.07 + (i + 1) * 0.12);
                        double z = -0.17 - i * 0.04;
                        double top = 1.42 + Math.sin((i + 1) / 6.0 * Math.PI) * 0.28;
                        m.box(Math.min(from, to), 1.14 - i * 0.07, z - 0.03, Math.max(from, to), top, z, i % 2 == 0 ? WHITE : l.skirt);
                    }
                }
            }
            case NINJA -> {
                m.box(-0.14, 1.36, -0.14, 0.14, 1.46, 0.14, l.ribbon);
                m.box(-0.12, 1.3, -0.34, 0.0, 1.42, -0.14, l.ribbon);
                m.box(-0.14, 1.24, -0.56, -0.02, 1.36, -0.34, l.ribbon);
                // A sword on the back.
                for (int i = 0; i < 8; i++) {
                    m.box(-0.22 + i * 0.05, 0.86 + i * 0.075, -0.18, -0.15 + i * 0.05, 0.95 + i * 0.075, -0.13,
                            i > 5 ? l.ribbon : 0x4A5060);
                }
            }
            case ROBOT -> {
                m.box(-0.13, 1.14, 0.121, 0.13, 1.34, 0.135, 0x141A24);
                m.box(-0.09, 1.2, 0.135, -0.03, 1.28, 0.14, l.eyes);
                m.box(0.03, 1.2, 0.135, 0.09, 1.28, 0.14, 0xFF5A5A);
                m.box(-0.15, 1.0, -0.2, 0.15, 1.34, -0.12, l.shoes);
            }
            case PANDA -> {
                m.box(-0.201, 1.24, -0.121, 0.201, 1.42, 0.121, 0x26242A);
                m.box(-0.12, 0.93, 0.101, 0.12, 1.14, 0.11, 0xFFF4DC);
                m.box(-0.06, 0.84, -0.2, 0.06, 0.96, -0.12, 0x26242A);
            }
            default -> {
            }
        }
    }

    /** The pivot is in the shoulder. */
    static void arm(Cosmetics.Boxes m, int side) {
        Look l = LOOKS[kind()];
        double x = side * 0.27;
        m.box(x - 0.07, -0.16, -0.075, x + 0.07, 0.06, 0.075, l.top);
        m.box(x - 0.05, -0.5, -0.055, x + 0.05, -0.16, 0.055, l.sleeve);
        m.box(x - 0.055, -0.62, -0.06, x + 0.055, -0.5, 0.06, l.hand);
    }

    /** The pivot is in the hip. */
    static void leg(Cosmetics.Boxes m, int side) {
        Look l = LOOKS[kind()];
        double x = side * 0.11;
        m.box(x - 0.075, -0.32, -0.08, x + 0.075, 0.02, 0.08, l.thigh);
        m.box(x - 0.076, -0.66, -0.081, x + 0.076, -0.32, 0.081, l.socks);
        m.box(x - 0.085, -0.75, -0.09, x + 0.085, -0.66, 0.13, l.shoes);
    }
}
