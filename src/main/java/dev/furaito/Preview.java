package dev.furaito;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A flat picture of a cosmetic item on a mannequin, for the catalog in the menu. */
public final class Preview {
    private record Part(double x1, double y1, double z1, double x2, double y2, double z2, int color, boolean item) {}

    public static void draw(DrawContext context, Module module, int type, int x, int y, int w, int h) {
        List<Part> parts = new ArrayList<>();
        Cosmetics.build(module, type, (x1, y1, z1, x2, y2, z2, color) ->
                parts.add(new Part(x1, y1, z1, x2, y2, z2, color, true)));

        // The picture is fitted to the item, the mannequin is cut off where it doesn't fit.
        double left = -0.25, right = 0.25, bottom = 9, top = -9;
        for (Part p : parts) {
            left = Math.min(left, p.x1);
            right = Math.max(right, p.x2);
            bottom = Math.min(bottom, p.y1);
            top = Math.max(top, p.y2);
        }
        if (Cosmetics.onHead(module)) {
            bottom = Math.min(bottom, 0.0);
        } else {
            bottom = Math.min(bottom, 0.95);
            top = Math.max(top, 1.5);
            parts.add(new Part(-0.25, 0.75, -0.125, 0.25, 1.5, 0.125, 0x56687F, false));
        }
        if (Cosmetics.onHead(module)) parts.add(new Part(-0.25, 0, -0.25, 0.25, 0.5, 0.25, 0x56687F, false));
        else parts.add(new Part(-0.23, 1.5, -0.23, 0.23, 1.96, 0.23, 0x6A7D96, false));

        // Hats and glasses are seen from the front, things on the back from behind.
        boolean front = Cosmetics.onHead(module) || module == Module.SHOULDER;
        parts.sort(Comparator.comparingDouble((Part p) -> front ? p.z2 : -p.z1));

        double scale = Math.min((w - 4) / (right - left), (h - 4) / (top - bottom));
        double cx = x + w / 2.0;
        double cy = y + h / 2.0;
        double midX = (left + right) / 2;
        double midY = (bottom + top) / 2;
        context.enableScissor(x, y, x + w, y + h);
        for (Part p : parts) {
            double a = ((front ? -p.x1 : p.x1) - (front ? -midX : midX)) * scale;
            double b = ((front ? -p.x2 : p.x2) - (front ? -midX : midX)) * scale;
            int sx1 = (int) Math.round(cx + Math.min(a, b));
            int sx2 = Math.max(sx1 + 1, (int) Math.round(cx + Math.max(a, b)));
            int sy1 = (int) Math.round(cy - (p.y2 - midY) * scale);
            int sy2 = Math.max(sy1 + 1, (int) Math.round(cy - (p.y1 - midY) * scale));
            context.fill(sx1, sy1, sx2, sy2, 0xFF000000 | p.color);
        }
        context.disableScissor();
    }
}
