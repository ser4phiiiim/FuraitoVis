package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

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

    /** Texts are reused: the HUD asks for the same ones many times every frame. */
    private static final Map<String, Text> TEXTS = new HashMap<>();

    public static Text styled(String value) {
        if (TEXTS.size() > 600) TEXTS.clear();
        return TEXTS.computeIfAbsent(value, v -> Text.literal(v).setStyle(FONT));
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

    private static final Identifier CIRCLE = Identifier.of("furaito", "textures/gui/circle.png");

    /**
     * A rectangle with round corners: four quarters of a smooth circle and three fills between them.
     * It is drawn in real screen pixels so that the edge stays sharp.
     */
    public static void round(DrawContext context, float x, float y, float w, float h, float radius, int color) {
        float k = (float) (context.getMatrices().m00 * MinecraftClient.getInstance().getWindow().getScaleFactor());
        int width = Math.round(w * k);
        int height = Math.round(h * k);
        int r = Math.min(Math.round(radius * k), Math.min(width, height) / 2);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(1 / k, 1 / k);
        if (r <= 0) {
            context.fill(0, 0, width, height, color);
        } else {
            corner(context, 0, 0, 0, 0, r, color);
            corner(context, width - r, 0, 32, 0, r, color);
            corner(context, 0, height - r, 0, 32, r, color);
            corner(context, width - r, height - r, 32, 32, r, color);
            context.fill(r, 0, width - r, r, color);
            context.fill(0, r, width, height - r, color);
            context.fill(r, height - r, width - r, height, color);
        }
        context.getMatrices().popMatrix();
    }

    private static void corner(DrawContext context, int x, int y, int u, int v, int size, int color) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, x, y, u, v, size, size, 32, 32, 64, 64, color);
    }
}
