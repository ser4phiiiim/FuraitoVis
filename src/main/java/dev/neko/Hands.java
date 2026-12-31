package dev.neko;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/** Position of the first person hands and the custom swing animations. */
public final class Hands {
    /** Where the player dragged this hand to, in blocks. */
    static double[] offset(boolean right) {
        String[] parts = Config.extra.getProperty("opt.hand." + (right ? "right" : "left"), "0;0").split(";");
        try {
            return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1])};
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return new double[2];
        }
    }

    static void setOffset(boolean right, double x, double y) {
        x = Math.max(-0.7, Math.min(0.7, x));
        y = Math.max(-0.5, Math.min(0.5, y));
        Config.extra.setProperty("opt.hand." + (right ? "right" : "left"), x + ";" + y);
    }

    static double size(boolean right) {
        try {
            return Double.parseDouble(Config.extra.getProperty("opt.hand.size." + (right ? "right" : "left"), "1"));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    static void resize(boolean right, double by) {
        double size = Math.max(0.4, Math.min(1.8, size(right) + by));
        Config.extra.setProperty("opt.hand.size." + (right ? "right" : "left"), String.valueOf(Math.round(size * 100) / 100.0));
    }

    /** Moves the matrices and returns the swing progress that the vanilla renderer should use. */
    public static float apply(MatrixStack matrices, AbstractClientPlayerEntity player, Hand hand, float swing, ItemStack item) {
        float side = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT) ? 1 : -1;

        double[] moved = offset(side > 0);
        matrices.translate(moved[0], moved[1], 0);

        float scale = 1;
        int which = Module.HANDS.setting(0);
        if (Module.HANDS.enabled && (which == 0 || (which == 1) == (side > 0))) {
            // The options go from -3 to +3 steps of 0.1 block; X is mirrored for the left hand.
            matrices.translate(side * (Module.HANDS.setting(1) - 3) * 0.1f,
                    (Module.HANDS.setting(2) - 3) * 0.1f, (Module.HANDS.setting(3) - 3) * 0.1f);
            scale = 0.7f + Module.HANDS.setting(4) * 0.15f;
        }

        boolean weapon = item.isIn(ItemTags.SWORDS) || item.isIn(ItemTags.AXES)
                || item.isOf(Items.TRIDENT) || item.isOf(Items.MACE);
        boolean animate = Module.SWING.enabled && swing > 0 && (Module.SWING.setting(1) == 0 || weapon);

        // Scale and rotate around the place where the hand is, not around the camera.
        matrices.translate(side * 0.56f, -0.52f, -0.72f);
        scale *= (float) size(side > 0);
        matrices.scale(scale, scale, scale);
        if (animate) {
            float wave = (float) Math.sin(swing * Math.PI);
            switch (Module.SWING.setting(0)) {
                case 1 -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360 * swing));
                case 2 -> matrices.translate(0, 0, -0.4f * wave);
                case 3 -> {
                    matrices.translate(0, -0.3f * wave, 0);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -50 * wave));
                }
                default -> {
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 25 * wave));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-85 * wave));
                }
            }
        }
        matrices.translate(side * -0.56f, 0.52f, 0.72f);
        return animate ? 0 : swing;
    }
}
