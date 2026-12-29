package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Items of the inventory that are recharging. The game only tells which part is left, so the seconds
 * are worked out from how fast that part shrinks.
 */
public final class Cooldowns {
    /** left is in ticks, or -1 while it is not known yet. */
    public record Entry(ItemStack stack, String name, int left) {
        public String time() {
            if (left < 0) return "...";
            return left >= 200 ? (left + 19) / 20 + " с" : String.format("%.1f с", left / 20f);
        }
    }

    private static final class Watch {
        float first;
        float last;
        int since;
        int total;
        String name;
    }

    private static final Map<Identifier, Watch> WATCHED = new HashMap<>();
    private static List<Entry> list = List.of();

    public static List<Entry> list() {
        return list;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null) {
            WATCHED.clear();
            list = List.of();
            return;
        }
        if (client.isPaused()) return;
        ItemCooldownManager manager = client.player.getItemCooldownManager();
        // One line per cooldown group; an item with its own name stands for the group.
        Map<Identifier, ItemStack> found = new LinkedHashMap<>();
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isEmpty() || manager.getCooldownProgress(stack, 0) <= 0) continue;
            Identifier group = manager.getGroup(stack);
            ItemStack known = found.get(group);
            if (known == null || !renamed(known) && renamed(stack)) found.put(group, stack);
        }
        // Finished ones: worth a notice when the wait was at least three seconds.
        WATCHED.entrySet().removeIf(e -> {
            if (found.containsKey(e.getKey())) return false;
            if (e.getValue().total >= 60) Notify.ready(e.getValue().name);
            return true;
        });
        List<Entry> next = new ArrayList<>();
        int age = client.player.age;
        found.forEach((group, stack) -> {
            float part = manager.getCooldownProgress(stack, 0);
            Watch watch = WATCHED.get(group);
            if (watch == null || part > watch.last + 0.001f) {
                watch = new Watch();
                watch.first = part;
                watch.since = age;
                WATCHED.put(group, watch);
            }
            watch.last = part;
            watch.name = stack.getName().getString().replaceAll("§.", "");
            int left = -1;
            if (age > watch.since && watch.first > part) {
                float perTick = (watch.first - part) / (age - watch.since);
                left = Math.round(part / perTick);
                watch.total = Math.round(1 / perTick);
            }
            next.add(new Entry(stack, watch.name, left));
        });
        list = next;
    }

    private static boolean renamed(ItemStack stack) {
        return !stack.getName().getString().equals(new ItemStack(stack.getItem()).getName().getString());
    }
}
