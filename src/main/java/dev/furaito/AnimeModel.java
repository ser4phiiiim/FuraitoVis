package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EntityPose;

/** Original anime characters made of boxes that replace the own player model in third person. */
public final class AnimeModel {
    private static final int SKIN = 0xFFDFCB;
    private static final int WHITE = 0xFFFFFF;
    private static final int LINE = 0x2A2030;

    private record Look(int hair, int eyes, int top, int skirt, int ribbon, int socks, int shoes) {}

    private static final Look[] LOOKS = {
            new Look(0xFF9EC4, 0x3FB68B, 0xF7F3F7, 0x3B3A68, 0xE8506E, 0x2A2A3A, 0x6B3B3B),
            new Look(0xE9EEF8, 0x4A8CFF, 0x2E3550, 0x9FB4E8, 0x4A8CFF, 0xF2F4FA, 0x2E3550),
            new Look(0x2B2433, 0xF2B134, 0x1F1C26, 0xC0364F, 0xF2B134, 0x1F1C26, 0x141218)};

    /** True when the ordinary model of this entity has to be hidden. */
    public static boolean replaces(int entityId) {
        MinecraftClient client = MinecraftClient.getInstance();
        AbstractClientPlayerEntity player = client.player;
        // The inventory keeps the ordinary model: ours is drawn only in the world.
        return player != null && player.getId() == entityId && draws(player)
                && !(client.currentScreen instanceof HandledScreen<?>);
    }

    static boolean draws(AbstractClientPlayerEntity player) {
        return Module.ANIME_MODEL.enabled && !player.isInvisible()
                && (player.getPose() == EntityPose.STANDING || player.getPose() == EntityPose.CROUCHING);
    }

    static void head(Cosmetics.Boxes m) {
        Look l = LOOKS[Module.ANIME_MODEL.setting(0)];
        int kind = Module.ANIME_MODEL.setting(0);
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
        if (kind == 0) {
            for (int side = -1; side <= 1; side += 2) {
                m.box(side * 0.31 - 0.04, 0.34, -0.14, side * 0.31 + 0.04, 0.44, -0.04, l.ribbon);
                for (int i = 0; i < 6; i++) {
                    double x = side * (0.34 + Math.sin(i * 0.55) * 0.07);
                    double r = 0.075 - i * 0.008;
                    m.box(x - r, 0.3 - i * 0.11, -0.09 - r, x + r, 0.41 - i * 0.11, -0.09 + r, l.hair);
                }
            }
        } else if (kind == 1) {
            m.box(-0.27, -0.55, -0.3, 0.27, 0.02, -0.22, l.hair);
            m.box(-0.21, -0.68, -0.29, 0.21, -0.55, -0.23, l.hair);
            m.box(0.19, 0.4, 0.27, 0.27, 0.45, 0.29, l.ribbon);
        } else {
            for (int side = -1; side <= 1; side += 2) {
                m.box(side * 0.17 - 0.09, 0.55, -0.06, side * 0.17 + 0.09, 0.63, 0.04, l.hair);
                m.box(side * 0.18 - 0.05, 0.63, -0.05, side * 0.18 + 0.05, 0.7, 0.03, l.hair);
                m.box(side * 0.17 - 0.045, 0.55, 0.04, side * 0.17 + 0.045, 0.62, 0.045, 0xFF9FBF);
            }
            m.box(-0.03, -0.05, 0.14, 0.03, 0.01, 0.17, l.ribbon);
        }
    }

    /** Heights are counted from the feet. */
    static void body(Cosmetics.Boxes m) {
        Look l = LOOKS[Module.ANIME_MODEL.setting(0)];
        m.box(-0.06, 1.4, -0.06, 0.06, 1.51, 0.06, SKIN);
        m.box(-0.2, 1.08, -0.12, 0.2, 1.42, 0.12, l.top);
        m.box(-0.16, 0.9, -0.1, 0.16, 1.08, 0.1, l.top);
        m.box(-0.17, 1.32, 0.12, 0.17, 1.42, 0.135, l.skirt);
        m.box(-0.05, 1.22, 0.135, 0.05, 1.33, 0.15, l.ribbon);
        m.box(-0.18, 0.86, -0.12, 0.18, 0.93, 0.12, l.ribbon);
        m.box(-0.22, 0.78, -0.15, 0.22, 0.87, 0.15, l.skirt);
        m.box(-0.25, 0.68, -0.18, 0.25, 0.78, 0.18, l.skirt);
    }

    /** The pivot is in the shoulder. */
    static void arm(Cosmetics.Boxes m, int side) {
        Look l = LOOKS[Module.ANIME_MODEL.setting(0)];
        double x = side * 0.27;
        m.box(x - 0.07, -0.16, -0.075, x + 0.07, 0.06, 0.075, l.top);
        m.box(x - 0.05, -0.5, -0.055, x + 0.05, -0.16, 0.055, SKIN);
        m.box(x - 0.055, -0.62, -0.06, x + 0.055, -0.5, 0.06, SKIN);
    }

    /** The pivot is in the hip. */
    static void leg(Cosmetics.Boxes m, int side) {
        Look l = LOOKS[Module.ANIME_MODEL.setting(0)];
        double x = side * 0.11;
        m.box(x - 0.075, -0.32, -0.08, x + 0.075, 0.02, 0.08, SKIN);
        m.box(x - 0.076, -0.66, -0.081, x + 0.076, -0.32, 0.081, l.socks);
        m.box(x - 0.085, -0.75, -0.09, x + 0.085, -0.66, 0.13, l.shoes);
    }
}
