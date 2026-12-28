package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Colors of the two themes, our font and smooth rounded shapes. */
public final class Ui {
    private static final Style FONT = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("furaito", "ui")));

    public static boolean light() {
        return Boolean.parseBoolean(Config.extra.getProperty("opt.light", "false"));
    }

    public static void toggleTheme() {
        Config.extra.setProperty("opt.light", String.valueOf(!light()));
    }

    public static int window() { return light() ? 0xF7F2F5F9 : 0xF5101419; }

    public static int card() { return light() ? 0xFFE6EBF2 : 0xFF171D25; }

    public static int cardHover() { return light() ? 0xFFDAE1EB : 0xFF202835; }

    public static int text() { return light() ? 0xFF18202B : 0xFFEEF4FB; }

    public static int dim() { return light() ? 0xFF66758A : 0xFF8494AA; }

    public static int off() { return light() ? 0xFFC3CCD9 : 0xFF2C3643; }

    /** The client color; on the light theme it is darkened so that it stays readable. */
    public static int accent() {
        int color = Config.accent();
        return light() ? mix(color, 0xFF000000, 0.32f) : color;
    }

    /** Text or knob placed on the accent color. */
    public static int onAccent() {
        return light() ? 0xFFFFFFFF : 0xFF0C1116;
    }

    public static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = a >>> shift & 255;
            int to = b >>> shift & 255;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }

    public static Text styled(String value) {
        return Text.literal(value).setStyle(FONT);
    }

    public static int width(String value) {
        return MinecraftClient.getInstance().textRenderer.getWidth(styled(value));
    }

    public static void text(DrawContext context, String value, int x, int y, int color) {
        context.drawText(MinecraftClient.getInstance().textRenderer, styled(value), x, y, color, false);
    }

    public static void centered(DrawContext context, String value, int x, int y, int color) {
        text(context, value, x - width(value) / 2, y, color);
    }

    /** A rectangle with round corners, drawn in real screen pixels so that the edge is smooth. */
    public static void round(DrawContext context, float x, float y, float w, float h, float radius, int color) {
        float k = (float) (context.getMatrices().m00 * MinecraftClient.getInstance().getWindow().getScaleFactor());
        int width = Math.round(w * k);
        int height = Math.round(h * k);
        int r = Math.min(Math.round(radius * k), Math.min(width, height) / 2);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(1 / k, 1 / k);
        context.fill(0, r, width, height - r, color);
        int alpha = color >>> 24;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * (double) r - dy * dy);
            int full = (int) Math.ceil(inset);
            // The half covered pixel at each end of the row.
            int edge = color & 0xFFFFFF | (int) (alpha * (full - inset)) << 24;
            for (int row : new int[]{i, height - 1 - i}) {
                context.fill(full, row, width - full, row + 1, color);
                if (full > 0 && edge >>> 24 > 0) {
                    context.fill(full - 1, row, full, row + 1, edge);
                    context.fill(width - full, row, width - full + 1, row + 1, edge);
                }
            }
        }
        context.getMatrices().popMatrix();
    }
}
