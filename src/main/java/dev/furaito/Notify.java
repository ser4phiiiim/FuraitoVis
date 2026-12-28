package dev.furaito;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Short messages above the hotbar. */
public final class Notify {
    private record Note(String text, long start) {}

    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 2200;

    public static void push(Module module) {
        NOTES.add(new Note(module.title + (module.enabled ? " enabled" : " disabled"), System.currentTimeMillis()));
        if (NOTES.size() > 4) NOTES.remove(0);
    }

    static void draw(DrawContext context, boolean editing) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(note -> now - note.start() > LIFE);
        List<Note> list = editing && NOTES.isEmpty() ? List.of(new Note("Example notification", now - 500)) : NOTES;
        if (list.isEmpty()) return;
        int widest = 0;
        for (Note note : list) widest = Math.max(widest, Ui.width(note.text()) + 34);
        Hud.Element e = Hud.Element.NOTIFICATIONS;
        Hud.place(e, context, widest, list.size() * 23 - 3, (context.getScaledWindowWidth() - widest) / 2,
                context.getScaledWindowHeight() - 90 - list.size() * 23);
        int y = e.y;
        for (Note note : list) {
            long age = now - note.start();
            float p = Math.max(0, Math.min(1, Math.min(age / 180f, (LIFE - age) / 250f)));
            p = 1 - (1 - p) * (1 - p);
            int w = Ui.width(note.text()) + 34;
            int x = e.x + (widest - w) / 2;
            int ny = y + Math.round((1 - p) * 8);
            if (p > 0.05f) {
                Ui.glass(context, x, ny, w, 20, 7, Ui.fade(Hud.back(), p));
                Ui.icon(context, "bolt", x + 7, ny + 5, 10, Ui.fade(Ui.accent(), p));
                context.fill(x + 22, ny + 5, x + 23, ny + 15, Ui.fade(0x50FFFFFF, p));
                Ui.text(context, note.text(), x + 28, ny + 6, Ui.fade(Ui.text(), p));
            }
            y += 23;
        }
    }
}
