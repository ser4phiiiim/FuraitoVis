package dev.furaito;

import net.minecraft.client.gui.DrawContext;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** The pill at the top: the client info, and while music plays it takes turns with the player. */
final class Island {
    /** How long each of the two views stays. */
    private static final long TURN = 30_000;

    private static long musicSince;
    private static Music.Track shown;
    private static float width, height, mix;
    private static long lastFrame;

    static void draw(DrawContext context, List<String> parts, String ping, boolean music) {
        Music.Track track = music ? Music.track() : null;
        long now = System.currentTimeMillis();
        if (track == null) musicSince = 0;
        else {
            shown = track;
            if (musicSince == 0) musicSince = now;
        }
        boolean player = track != null && (now - musicSince) / TURN % 2 == 0;
        if (parts.isEmpty() && shown == null) return;

        int mainWidth = 28;
        for (String part : parts) mainWidth += Ui.width(part) + 13;
        float targetWidth = player ? 190 : mainWidth;
        float targetHeight = player ? 30 : 20;

        float step = Math.min(1f, Math.min(50, now - lastFrame) / 1000f * 12);
        lastFrame = now;
        if (width == 0 || Ui.option("animations", 0, 2) == 1) step = 1;
        width += (targetWidth - width) * step;
        height += (targetHeight - height) * step;
        mix += ((player ? 1 : 0) - mix) * step;

        int w = Math.round(width);
        int h = Math.round(height);
        Hud.Element e = Hud.Element.WATERMARK;
        Hud.place(e, context, w, h, (context.getScaledWindowWidth() - w) / 2, 6);
        Ui.glass(context, e.x, e.y, w, h, h / 2f, Hud.back());

        context.enableScissor(e.x, e.y, e.x + w, e.y + h);
        // The old view fades out before the new one appears, so the two never overlap.
        float main = Math.max(0, 1 - mix * 2);
        float song = Math.max(0, mix * 2 - 1);
        if (main > 0.03f) {
            int x = e.x + 9;
            int y = e.y + (h - 20) / 2;
            Ui.icon(context, "plane", x, y + 5, 10, Ui.fade(Ui.accent(), main));
            x += 19;
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) context.fill(x - 7, y + 6, x - 6, y + 14, Ui.fade(0x50FFFFFF, main));
                Ui.text(context, parts.get(i), x, y + 6, Ui.fade(Ui.text(), main));
                x += Ui.width(parts.get(i)) + 13;
            }
        }
        if (song > 0.03f && shown != null) player(context, e, w, h, song);
        context.disableScissor();

        // The clock and the ping stand next to the player.
        if (song > 0.03f) {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            Ui.text(context, time, e.x - Ui.width(time) - 8, e.y + h / 2 - 4, Ui.fade(0xFFEEF4FB, song));
            Ui.text(context, ping, e.x + w + 8, e.y + h / 2 - 4, Ui.fade(Ui.accent(), song));
        }
    }

    private static void player(DrawContext context, Hud.Element e, int w, int h, float alpha) {
        int x = e.x;
        int y = e.y + (h - 30) / 2;
        // An equalizer in place of the cover picture.
        Ui.round(context, x + 5, y + 4, 22, 22, 7, Ui.fade(Ui.accent(), alpha * 0.3f));
        for (int i = 0; i < 4; i++) {
            float bar = 4 + 9 * (float) Math.abs(Math.sin(System.currentTimeMillis() / (170.0 + i * 37) + i * 1.7));
            Ui.round(context, x + 9 + i * 4, y + 15 - bar / 2, 2, bar, 1, Ui.fade(Ui.accent(), alpha));
        }
        String name = shown.artist().isBlank() ? shown.title() : shown.title() + " - " + shown.artist();
        Ui.text(context, Page.cut(name, w - 44), x + 33, y + 5, Ui.fade(Ui.text(), alpha));
        String from = clock(shown.now());
        String to = clock(shown.length());
        Ui.text(context, from, x + 33, y + 17, Ui.fade(Ui.dim(), alpha));
        Ui.text(context, to, x + w - 12 - Ui.width(to), y + 17, Ui.fade(Ui.dim(), alpha));
        float left = x + 38 + Ui.width(from);
        float length = x + w - 17 - Ui.width(to) - left;
        if (length < 8) return;
        float part = shown.length() > 0 ? shown.now() / (float) shown.length() : 0;
        Ui.round(context, left, y + 20, length, 2, 1, Ui.fade(0x50FFFFFF, alpha));
        if (part > 0.01f) Ui.round(context, left, y + 20, length * part, 2, 1, Ui.fade(0xFFFFFFFF, alpha));
    }

    private static String clock(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}
