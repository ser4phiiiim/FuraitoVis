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

    public static final String[] THEMES = {"Тёмная", "Светлая", "Чёрная", "Синяя"};
    private static final int[] WINDOW = {0x050505, 0xF4F5F7, 0x000000, 0x0C1424};
    private static final int[] CARD = {0x0E0E0F, 0xEAEBEE, 0x070708, 0x121D33};
    private static final int[] HOVER = {0x19191B, 0xDEE0E5, 0x111113, 0x1B2A48};
    private static final int[] OFF = {0x26262A, 0xC5C8CF, 0x222226, 0x30436A};
    private static final int[] DIM = {0x7D7D83, 0x696C75, 0x7D7D83, 0x8FA3C4};
    private static final int[] LINE = {0x1D1D20, 0xD9DBE0, 0x18181A, 0x22304D};

    /** A number from the look settings, kept in the config. */
    public static int option(String name, int fallback, int size) {
        try {
            return Math.floorMod(Integer.parseInt(Config.extra.getProperty("opt." + name, String.valueOf(fallback))), size);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void setOption(String name, int value) {
        Config.extra.setProperty("opt." + name, String.valueOf(value));
    }

    public static int theme() {
        // Versions before 1.1 only remembered whether the theme is light.
        return option("theme", Boolean.parseBoolean(Config.extra.getProperty("opt.light", "false")) ? 1 : 0, THEMES.length);
    }

    public static boolean light() {
        return theme() == 1;
    }

    public static int window() {
        int alpha = new int[]{0xF5, 0xDC, 0xBE}[option("alpha", 0, 3)];
        return alpha << 24 | WINDOW[theme()];
    }

    public static int card() { return 0xFF000000 | CARD[theme()]; }

    public static int cardHover() { return 0xFF000000 | HOVER[theme()]; }

    public static int text() { return light() ? 0xFF18202B : 0xFFEEF4FB; }

    public static int dim() { return 0xFF000000 | DIM[theme()]; }

    public static int off() { return 0xFF000000 | OFF[theme()]; }

    public static int line() { return 0xFF000000 | LINE[theme()]; }

    /** A card with the thin border that every block of the menu has. */
    public static void panel(DrawContext context, float x, float y, float w, float h, float radius, int color) {
        round(context, x, y, w, h, radius, line());
        round(context, x + 0.6f, y + 0.6f, w - 1.2f, h - 1.2f, radius - 0.6f, color);
    }

    /** A picture from our textures, painted in one color. */
    public static void icon(DrawContext context, String name, int x, int y, int size, int color) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("furaito", "textures/gui/" + name + ".png"),
                x, y, 0, 0, size, size, 64, 64, 64, 64, color);
    }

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
        // The rounding setting changes cards and windows; pills and circles keep their shape.
        if (radius * 2 < Math.min(w, h) - 1) radius *= new float[]{1f, 0.25f, 1.6f}[option("corners", 0, 3)];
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
