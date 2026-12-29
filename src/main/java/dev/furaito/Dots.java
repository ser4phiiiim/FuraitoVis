package dev.furaito;

import net.minecraft.client.gui.DrawContext;

/** Slowly falling dots behind the menus. */
final class Dots {
    static void draw(DrawContext context, int width, int height) {
        if (Ui.option("animations", 0, 2) == 1) return;
        double time = System.currentTimeMillis() % 10_000_000L / 1000.0;
        for (int i = 0; i < 90; i++) {
            float x = (float) ((i * 137.508 + Math.sin(time * 0.4 + i) * 12) % width);
            float y = (float) ((i * 71.3 + time * (6 + i % 5 * 3)) % height);
            float size = i % 7 == 0 ? 2 : 1;
            Ui.round(context, x, y, size, size, size / 2, 0x38FFFFFF + (i % 4 << 24));
        }
    }
}
