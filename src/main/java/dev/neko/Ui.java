package dev.neko;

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
    private static final Style FONT = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("neko", "ui")));

    public static final StyleSpriteSource.Font TITLE_FONT = new StyleSpriteSource.Font(Identifier.of("neko", "title"));
    private static final Style TITLE = Style.EMPTY.withFont(TITLE_FONT);
    private static final Map<String, Integer> WIDTHS = new HashMap<>();
    /** The font the cached widths were measured with. */
    private static int measured = -1;

    public static void title(DrawContext context, String value, int x, int y, int color) {
        context.drawText(MinecraftClient.getInstance().textRenderer, Text.literal(value).setStyle(TITLE), x, y, color, false);
    }

    public static int titleWidth(String value) {
        return MinecraftClient.getInstance().textRenderer.getWidth(Text.literal(value).setStyle(TITLE));
    }

    public static final String[] THEMES = {"Тёмная", "Светлая", "Чёрная", "Синяя", "Стекло"};
    private static final int[] WINDOW = {0x0A0A0B, 0xF4F5F7, 0x000000, 0x0C1424, 0x09090B};
    private static final int[] CARD = {0x111113, 0xEAEBEE, 0x070708, 0x121D33, 0xFFFFFF};
    private static final int[] HOVER = {0x1B1B1E, 0xDEE0E5, 0x111113, 0x1B2A48, 0xFFFFFF};
    private static final int[] OFF = {0x2A2A2E, 0xC5C8CF, 0x222226, 0x30436A, 0xFFFFFF};
    private static final int[] DIM = {0x8B8B93, 0x696C75, 0x8B8B93, 0x8FA3C4, 0x9A9AA2};
    private static final int[] LINE = {0x222225, 0xD9DBE0, 0x1C1C1F, 0x22304D, 0xFFFFFF};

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

    private static final int GLASS = 4;

    public static boolean glass() {
        return theme() == GLASS;
    }

    public static boolean light() {
        return theme() == 1;
    }

    public static int window() {
        int alpha = (glass() ? new int[]{0xD6, 0xAC, 0x84} : new int[]{0xF5, 0xDC, 0xBE})[option("alpha", 0, 3)];
        return alpha << 24 | WINDOW[theme()];
    }

    public static int card() { return (glass() ? 0x12000000 : 0xFF000000) | CARD[theme()]; }

    public static int cardHover() { return (glass() ? 0x24000000 : 0xFF000000) | HOVER[theme()]; }

    public static int text() { return light() ? 0xFF18202B : 0xFFEEF4FB; }

    public static int dim() { return 0xFF000000 | DIM[theme()]; }

    public static int off() { return (glass() ? 0x38000000 : 0xFF000000) | OFF[theme()]; }

    public static int line() { return (glass() ? 0x30000000 : 0xFF000000) | LINE[theme()]; }

    /** The card of the menu and the HUD: a hairline border, or glass on the glass theme. */
    public static void panel(DrawContext context, float x, float y, float w, float h, float radius, int fill) {
        if (glass()) {
            glass(context, x, y, w, h, radius, fill);
            return;
        }
        round(context, x, y, w, h, radius, fade(line(), (fill >>> 24) / 255f));
        round(context, x + 0.75f, y + 0.75f, w - 1.5f, h - 1.5f, radius - 0.75f, fill);
    }

    /** A picture from our textures, painted in one color. */
    public static void icon(DrawContext context, String name, int x, int y, int size, int color) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("neko", "textures/gui/" + name + ".png"),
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
        // The HUD measures the same texts many times every frame.
        if (measured != Fonts.current()) {
            measured = Fonts.current();
            WIDTHS.clear();
        }
        Integer known = WIDTHS.get(value);
        if (known != null) return known;
        int width = MinecraftClient.getInstance().textRenderer.getWidth(styled(value));
        // Until the font is loaded the answer would be wrong for good.
        if (MinecraftClient.getInstance().getOverlay() == null) {
            if (WIDTHS.size() > 800) WIDTHS.clear();
            WIDTHS.put(value, width);
        }
        return width;
    }

    public static void text(DrawContext context, String value, int x, int y, int color) {
        context.drawText(MinecraftClient.getInstance().textRenderer, styled(value), x, y, color, false);
    }

    public static void centered(DrawContext context, String value, int x, int y, int color) {
        text(context, value, x - width(value) / 2, y, color);
    }

    private static final Identifier CIRCLE = Identifier.of("neko", "textures/gui/circle.png");

    /**
     * A rectangle with round corners: four quarters of a smooth circle and three fills between them.
     * It is drawn in real screen pixels so that the edge stays sharp.
     */
    public static void round(DrawContext context, float x, float y, float w, float h, float radius, int color) {
        float k = (float) (context.getMatrices().m00 * MinecraftClient.getInstance().getWindow().getScaleFactor());
        int width = Math.round(w * k);
        int height = Math.round(h * k);
        radius = radius(w, h, radius);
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

    /** The rounding setting changes cards and windows; pills and circles keep their shape. */
    private static float radius(float w, float h, float radius) {
        if (radius * 2 >= Math.min(w, h) - 1) return radius;
        return radius * new float[]{1f, 0.25f, 1.6f}[option("corners", 0, 3)];
    }

    /** The color with its transparency multiplied, for things that fade in and out. */
    public static int fade(int color, float alpha) {
        int a = Math.round((color >>> 24) * Math.max(0, Math.min(1, alpha)));
        return a << 24 | color & 0xFFFFFF;
    }

    /**
     * A pane of glass: soft shadow, the blurred picture behind it (on screens that have one),
     * a tint and a bright rim that is stronger at the top.
     */
    public static void glass(DrawContext context, float x, float y, float w, float h, float radius, int tint) {
        pane(context, x, y, w, h, radius, tint, 0x50FFFFFF, 0x20FFFFFF);
    }

    /** A quiet card inside a window: the same pane with a barely visible rim. */
    public static void card(DrawContext context, float x, float y, float w, float h, float radius, int tint) {
        pane(context, x, y, w, h, radius, tint, 0x1CFFFFFF, 0x10FFFFFF);
    }

    private static void pane(DrawContext context, float x, float y, float w, float h, float radius, int tint,
                             int top, int side) {
        float alpha = (tint >>> 24) > 0 ? 1 : 0;
        if (alpha == 0 || w < 2 || h < 2) return;
        round(context, x - 1.5f, y, w + 3, h + 3, radius + 2, 0x16000000);
        float k = (float) (context.getMatrices().m00 * MinecraftClient.getInstance().getWindow().getScaleFactor());
        int width = Math.round(w * k);
        int height = Math.round(h * k);
        int r = Math.max(0, Math.min(Math.round(radius(w, h, radius) * k), Math.min(width, height) / 2));
        Backgrounds.frost(context, x, y, width, height, r, k);
        round(context, x, y, w, h, radius, tint);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(1 / k, 1 / k);
        context.fill(r, 0, width - r, 1, top);
        context.fill(r, height - 1, width - r, height, side);
        context.fill(0, r, 1, height - r, side);
        context.fill(width - 1, r, width, height - r, side);
        for (int row = 0; row < r; row++) {
            int inset = inset(r, row);
            int next = row == 0 ? r : inset(r, row - 1);
            int length = Math.max(1, next - inset);
            context.fill(inset, row, inset + length, row + 1, top);
            context.fill(width - inset - length, row, width - inset, row + 1, top);
            context.fill(inset, height - row - 1, inset + length, height - row, side);
            context.fill(width - inset - length, height - row - 1, width - inset, height - row, side);
        }
        context.getMatrices().popMatrix();
    }

    /** How far the round corner of radius r is from the side in the given pixel row. */
    static int inset(int r, int row) {
        double dy = r - row - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    private static void corner(DrawContext context, int x, int y, int u, int v, int size, int color) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, x, y, u, v, size, size, 32, 32, 64, 64, color);
    }
}
