package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Short messages above the hotbar. */
public final class Notify {
    private record Note(String text, long start, long life) {}

    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 2200;
    private static final Map<String, Integer> EFFECTS = new HashMap<>();
    private static final Set<EquipmentSlot> WORN = new HashSet<>();

    public static void push(Module module) {
        add(module.title + (module.enabled ? " enabled" : " disabled"), LIFE);
    }

    private static void add(String text, long life) {
        NOTES.add(new Note(text, System.currentTimeMillis(), life));
        if (NOTES.size() > 4) NOTES.remove(0);
    }

    static void info(String text) {
        add(text, 6000);
    }

    static void ready(String name) {
        if (Module.NOTIFICATIONS.enabled && Module.NOTIFICATIONS.setting(1) == 1) add(name + ": снова готово", 3500);
    }

    /** Watches for an effect that is ending and armor that is about to break. */
    public static void tick(MinecraftClient client) {
        if (client.player == null || !client.player.isAlive()) {
            EFFECTS.clear();
            WORN.clear();
            return;
        }
        if (!Module.NOTIFICATIONS.enabled) return;
        Map<String, Integer> now = new HashMap<>();
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            if (effect.isInfinite() || !effect.shouldShowIcon()) continue;
            String name = effect.getEffectType().value().getName().getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            now.put(name, effect.getDuration());
        }
        if (Module.NOTIFICATIONS.setting(0) == 1) {
            now.forEach((name, left) -> {
                Integer before = EFFECTS.get(name);
                if (before != null && before > 300 && left <= 300) add("Эффект " + name + " закончится через 15 секунд", 4000);
            });
            EFFECTS.forEach((name, before) -> {
                if (!now.containsKey(name) && before <= 40) add("Эффект " + name + " закончился", 3000);
            });
        }
        EFFECTS.clear();
        EFFECTS.putAll(now);
        if (Module.NOTIFICATIONS.setting(2) == 0) return;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            boolean low = stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() < stack.getMaxDamage() / 10;
            if (!low) WORN.remove(slot);
            else if (WORN.add(slot)) add(stack.getName().getString() + ": скоро сломается", 4000);
        }
    }

    static void draw(DrawContext context, boolean editing) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(note -> now - note.start() > note.life());
        List<Note> list = editing && NOTES.isEmpty() ? List.of(new Note("Эффект Сила II закончится через 15 секунд", now - 500, LIFE)) : NOTES;
        if (list.isEmpty()) return;
        int widest = 0;
        for (Note note : list) widest = Math.max(widest, Ui.width(note.text()) + 34);
        Hud.Element e = Hud.Element.NOTIFICATIONS;
        Hud.place(e, context, widest, list.size() * 23 - 3, (context.getScaledWindowWidth() - widest) / 2,
                context.getScaledWindowHeight() - 90 - list.size() * 23);
        int y = e.y;
        for (Note note : list) {
            long age = now - note.start();
            float p = Math.max(0, Math.min(1, Math.min(age / 180f, (note.life() - age) / 250f)));
            p = 1 - (1 - p) * (1 - p);
            int w = Ui.width(note.text()) + 34;
            int x = e.x + (widest - w) / 2;
            int ny = y + Math.round((1 - p) * 8);
            if (p > 0.05f) {
                Ui.panel(context, x, ny, w, 20, 7, Ui.fade(Hud.back(), p));
                Ui.icon(context, "bolt", x + 7, ny + 5, 10, Ui.fade(Ui.accent(), p));
                context.fill(x + 22, ny + 5, x + 23, ny + 15, Ui.fade(0x50FFFFFF, p));
                Ui.text(context, note.text(), x + 28, ny + 6, Ui.fade(Ui.text(), p));
            }
            y += 23;
        }
    }
}
