package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Hud {
    private static final int WHITE = 0xFFEEF4FB;

    /** A movable part of the HUD and the module that turns it on. */
    public enum Element {
        WATERMARK(Module.WATERMARK), COORDS(Module.COORDS), SPEED(Module.SPEED), CLOCK(Module.CLOCK), CPS(Module.CPS),
        KEYSTROKES(Module.KEYSTROKES), TARGET(Module.TARGET), EFFECTS(Module.EFFECTS), BINDS(Module.BIND_LIST),
        ARMOR(Module.ARMOR), COOLDOWNS(Module.COOLDOWNS), NOTIFICATIONS(Module.NOTIFICATIONS),
        MINIMAP(Module.MINIMAP), INVENTORY(Module.INVENTORY_HUD), SESSION(Module.SESSION),
        SCOREBOARD(Module.SCOREBOARD), BOSSBAR(Module.BOSSBAR);

        public final Module module;
        /** Where it was drawn last time; the editor uses this to pick it up. */
        public int x, y, w, h;

        Element(Module module) { this.module = module; }

        public boolean contains(double px, double py) {
            return w > 0 && px >= x && px < x + w && py >= y && py < y + h;
        }

        /** Puts the element at the given place. Kept as a part of the free space, so it survives a resize. */
        public void move(int newX, int newY, int screenWidth, int screenHeight) {
            float fx = clamp(newX / (float) Math.max(1, screenWidth - w));
            float fy = clamp(newY / (float) Math.max(1, screenHeight - h));
            Config.extra.setProperty("opt.hud." + name(), fx + ";" + fy);
        }

        boolean scalable() {
            return this == SCOREBOARD || this == BOSSBAR;
        }

        float scale() {
            try {
                return Float.parseFloat(Config.extra.getProperty("opt.hud.size." + name(), "1"));
            } catch (NumberFormatException e) {
                return 1;
            }
        }

        void resize(double by) {
            double size = Math.max(0.5, Math.min(2, scale() + by));
            Config.extra.setProperty("opt.hud.size." + name(), String.valueOf(Math.round(size * 10) / 10.0));
        }

        public void reset() {
            Config.extra.remove("opt.hud.size." + name());
            Config.extra.remove("opt.hud." + name());
        }
    }

    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    private static boolean wasAttacking = false;
    private static final Map<String, Float> ANIMATIONS = new HashMap<>();
    private static long lastFrame;
    private static float step;
    /** Where the next info line without a chosen place goes. */
    private static int row;
    private static LivingEntity shownTarget;

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

    private static float animate(String key, float target, float start) {
        float value = ANIMATIONS.getOrDefault(key, start);
        value += (target - value) * Math.min(1f, step * 14);
        if (Math.abs(target - value) < 0.003f) value = target;
        ANIMATIONS.put(key, value);
        return value;
    }

    static int back() {
        return Ui.window() & 0xFFFFFF | (Ui.glass() ? 0xA0000000 : 0xD0000000);
    }

    /** Remembers the size of the element and finds its place: the chosen one or the usual one. */
    static void place(Element e, DrawContext context, int w, int h, int defaultX, int defaultY) {
        int freeX = context.getScaledWindowWidth() - w;
        int freeY = context.getScaledWindowHeight() - h;
        e.w = w;
        e.h = h;
        e.x = defaultX;
        e.y = defaultY;
        String saved = Config.extra.getProperty("opt.hud." + e.name());
        if (saved != null) {
            try {
                String[] parts = saved.split(";");
                e.x = Math.round(clamp(Float.parseFloat(parts[0])) * freeX);
                e.y = Math.round(clamp(Float.parseFloat(parts[1])) * freeY);
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException ignored) {
                // A broken line in the config: the usual place is kept.
            }
        }
        e.x = Math.max(0, Math.min(e.x, freeX));
        e.y = Math.max(0, Math.min(e.y, freeY));
    }

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        boolean attacking = client.options.attackKey.isPressed();
        long now = System.currentTimeMillis();
        if (attacking && !wasAttacking) CLICKS.add(now);
        wasAttacking = attacking;
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();

        // The editor draws the HUD by itself.
        if (client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()
                || client.currentScreen instanceof HudEditor) return;

        if (client.options.getPerspective().isFirstPerson() && client.currentScreen == null) {
            // The real centre of the window: width / 2 is half a pixel off on odd sizes.
            float scale = (float) client.getWindow().getScaleFactor();
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(client.getWindow().getFramebufferWidth() / (2f * scale) - 0.5f,
                    client.getWindow().getFramebufferHeight() / (2f * scale) - 0.5f);
            if (Module.CROSSHAIR.enabled) crosshair(context, 0, 0, Config.accent());
            if (Module.HIT_MARKER.enabled && System.currentTimeMillis() - Effects.hitTime < 250) {
                for (int d = 3; d <= 6; d++) {
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) context.fill(sx * d, sy * d, sx * d + 1, sy * d + 1, WHITE);
                    }
                }
            }
            context.getMatrices().popMatrix();
        }

        draw(context, false);
    }

    /** Draws every enabled element. In the editor the empty ones show an example. */
    static void draw(DrawContext context, boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        long now = System.nanoTime();
        step = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        for (Element e : Element.values()) e.w = 0;
        row = Module.WATERMARK.enabled ? 28 : 6;

        if (Module.WATERMARK.enabled) watermark(context, client);
        if (Module.COORDS.enabled) {
            coords(context, client);
        }
        if (Module.SPEED.enabled) info(context, Element.SPEED, "Speed", String.format("%.1f b/s", Effects.speed));
        if (Module.CLOCK.enabled) {
            info(context, Element.CLOCK, "Time", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (Module.CPS.enabled) info(context, Element.CPS, "CPS", String.valueOf(CLICKS.size()));
        if (Module.KEYSTROKES.enabled) keystrokes(context, client);
        if (Module.TARGET.enabled) target(context, client, editing);
        if (Module.EFFECTS.enabled) effects(context, client, editing);
        if (Module.BIND_LIST.enabled) binds(context, editing);
        if (Module.ARMOR.enabled) armor(context, client, editing);
        if (Module.COOLDOWNS.enabled) cooldowns(context, editing);
        if (Module.NOTIFICATIONS.enabled) Notify.draw(context, editing);
        if (Module.MINIMAP.enabled) minimap(context, client);
        if (Module.INVENTORY_HUD.enabled) inventory(context, client);
        if (Module.SESSION.enabled) session(context);
        if (Module.SCOREBOARD.enabled && !Module.hidden(5)) SidePanels.scoreboard(context, editing);
        if (Module.BOSSBAR.enabled && !Module.hidden(4)) SidePanels.bossbar(context, editing);
        if (!editing) PlusFx.hud(context);
    }

    private static void info(DrawContext context, Element e, String name, String value) {
        int w = Ui.width(name) + Ui.width(value) + 21;
        place(e, context, w, 16, 6, row);
        if (!Config.extra.containsKey("opt.hud." + e.name())) row += 19;
        Ui.panel(context, e.x, e.y, w, 16, 6, back());
        Ui.text(context, name, e.x + 7, e.y + 4, Ui.accent());
        Ui.text(context, value, e.x + 14 + Ui.width(name), e.y + 4, Ui.text());
    }

    private static void watermark(DrawContext context, MinecraftClient client) {
        PlayerListEntry entry = client.getNetworkHandler() == null ? null
                : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        String ping = (entry == null ? 0 : entry.getLatency()) + " ms";
        String[] all = {
                "Neko",
                client.getCurrentFps() + " fps",
                ping,
                client.player.getName().getString(),
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                client.player.getBlockX() + " " + client.player.getBlockY() + " " + client.player.getBlockZ(),
                client.getCurrentServerEntry() == null ? "Singleplayer" : client.getCurrentServerEntry().address
        };
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < all.length; i++) {
            if (Module.WATERMARK.setting(i) != 0) parts.add(all[i]);
        }
        Island.draw(context, parts, ping, Module.WATERMARK.setting(7) == 1);
    }

    private static void coords(DrawContext context, MinecraftClient client) {
        String value = "x" + client.player.getBlockX() + " y" + client.player.getBlockY() + " z" + client.player.getBlockZ()
                + "  " + client.player.getHorizontalFacing().asString();
        int w = Ui.width(value) + 32;
        Element e = Element.COORDS;
        place(e, context, w, 18, 6, context.getScaledWindowHeight() - 24);
        Ui.panel(context, e.x, e.y, w, 18, 7, back());
        Ui.icon(context, "pin", e.x + 7, e.y + 4, 10, Ui.accent());
        context.fill(e.x + 21, e.y + 5, e.x + 22, e.y + 13, 0x50FFFFFF);
        Ui.text(context, value, e.x + 26, e.y + 5, Ui.text());
    }

    private static void cooldowns(DrawContext context, boolean editing) {
        List<Cooldowns.Entry> list = Cooldowns.list();
        if (list.isEmpty() && !editing) return;
        int w = 136;
        for (Cooldowns.Entry c : list) w = Math.max(w, Math.min(200, Ui.width(c.name()) + 64));
        Element e = Element.COOLDOWNS;
        place(e, context, w, 27 + Math.max(1, list.size()) * 15, context.getScaledWindowWidth() - w - 6,
                context.getScaledWindowHeight() / 2 + 20);
        panel(context, e, "hourglass", "Cooldowns");
        if (list.isEmpty()) Ui.text(context, "Пока пусто", e.x + 8, e.y + 27, Ui.dim());
        int y = e.y + 24;
        for (Cooldowns.Entry c : list) {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(e.x + 7, y + 1);
            context.getMatrices().scale(0.75f, 0.75f);
            context.drawItem(c.stack(), 0, 0);
            context.getMatrices().popMatrix();
            String time = c.time();
            Ui.text(context, Page.cut(c.name(), w - 34 - Ui.width(time)), e.x + 22, y + 3, Ui.text());
            Ui.text(context, time, e.x + w - 7 - Ui.width(time), y + 3, Ui.accent());
            y += 15;
        }
    }

    private static void inventory(DrawContext context, MinecraftClient client) {
        Element e = Element.INVENTORY;
        place(e, context, 170, 79, 6, context.getScaledWindowHeight() - 130);
        int totems = 0;
        var items = client.player.getInventory();
        for (int i = 0; i < items.size(); i++) {
            if (items.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) totems += items.getStack(i).getCount();
        }
        panel(context, e, "grid", totems > 0 ? "Inventory, тотемов: " + totems : "Inventory");
        for (int i = 0; i < 27; i++) {
            var stack = items.getStack(9 + i);
            int x = e.x + 5 + (i % 9) * 18;
            int y = e.y + 24 + (i / 9) * 18;
            context.drawItem(stack, x, y);
            context.drawStackOverlay(client.textRenderer, stack, x, y);
        }
    }

    private static void session(DrawContext context) {
        Element e = Element.SESSION;
        String[][] rows = {{"В игре", Session.time()}, {"Убийств", "" + Session.kills}, {"Смертей", "" + Session.deaths}};
        place(e, context, 112, 70, 6, context.getScaledWindowHeight() / 2 - 80);
        panel(context, e, "hourglass", "Session");
        for (int i = 0; i < rows.length; i++) {
            int y = e.y + 27 + i * 13;
            Ui.text(context, rows[i][0], e.x + 8, y, Ui.dim());
            Ui.text(context, rows[i][1], e.x + e.w - 8 - Ui.width(rows[i][1]), y, Ui.text());
        }
    }

    private static void minimap(DrawContext context, MinecraftClient client) {
        int size = 84 + Module.MINIMAP.setting(1) * 24;
        Element e = Element.MINIMAP;
        place(e, context, size, size, context.getScaledWindowWidth() - size - 6, 6);
        Ui.panel(context, e.x, e.y, size, size, 8, back());
        Minimap.draw(context, client, e.x + 3, e.y + 3, size - 6);
    }

    private static void keystrokes(DrawContext context, MinecraftClient client) {
        Element e = Element.KEYSTROKES;
        place(e, context, 68, 68, 6, context.getScaledWindowHeight() - 82);
        key(context, "W", client.options.forwardKey, e.x + 23, e.y, 22);
        key(context, "A", client.options.leftKey, e.x, e.y + 23, 22);
        key(context, "S", client.options.backKey, e.x + 23, e.y + 23, 22);
        key(context, "D", client.options.rightKey, e.x + 46, e.y + 23, 22);
        key(context, "LMB", client.options.attackKey, e.x, e.y + 46, 33);
        key(context, "SPACE", client.options.jumpKey, e.x + 35, e.y + 46, 33);
    }

    private static void key(DrawContext context, String label, KeyBinding key, int x, int y, int w) {
        float down = animate("key" + label, key.isPressed() ? 1 : 0, 0);
        Ui.panel(context, x, y, w, 21, 6, Ui.mix(back(), Ui.accent(), down));
        Ui.centered(context, label, x + w / 2, y + 7, Ui.mix(Ui.text(), Ui.onAccent(), down));
    }

    private static void target(DrawContext context, MinecraftClient client, boolean editing) {
        LivingEntity target = Effects.target(client);
        if (target == null && editing) target = client.player;
        if (target != null && target.isInvisible() && !editing) target = null;
        float appear = animate("target", target != null ? 1 : 0, 0);
        if (target != null) shownTarget = target;
        if (appear <= 0 || shownTarget == null) {
            shownTarget = null;
            return;
        }
        String name = shownTarget.getName().getString();
        String hp = String.format("%.0f HP", shownTarget.getHealth());
        int w = Math.max(130, 46 + Ui.width(name) + 8 + Ui.width(hp));
        Element e = Element.TARGET;
        place(e, context, w, 36, context.getScaledWindowWidth() / 2 + 20, context.getScaledWindowHeight() / 2 + 20);

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(e.x + w / 2f, e.y + 18f);
        float size = 0.7f + 0.3f * appear;
        context.getMatrices().scale(size, size);
        context.getMatrices().translate(-(e.x + w / 2f), -(e.y + 18f));
        Ui.panel(context, e.x, e.y, w, 36, 9, back());
        int slot = 0;
        for (EquipmentSlot part : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
                EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = shownTarget.getEquippedStack(part);
            if (stack.isEmpty()) continue;
            if (slot == 0) Ui.panel(context, e.x + 18, e.y + 39, 104, 18, 6, back());
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(e.x + 22 + slot * 16, e.y + 42);
            context.getMatrices().scale(0.75f, 0.75f);
            context.drawItem(stack, 0, 0);
            context.getMatrices().popMatrix();
            slot++;
        }
        if (shownTarget instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(context, player.getSkin(), e.x + 6, e.y + 6, 24);
        } else {
            // Mobs have no head picture: the first letter of the name instead.
            Ui.round(context, e.x + 6, e.y + 6, 24, 24, 6, Ui.cardHover());
            Ui.centered(context, name.isEmpty() ? "?" : name.substring(0, 1), e.x + 18, e.y + 14, Ui.accent());
        }
        Ui.text(context, name, e.x + 36, e.y + 8, Ui.text());
        Ui.text(context, hp, e.x + w - 8 - Ui.width(hp), e.y + 8, Ui.accent());
        float part = clamp(shownTarget.getHealth() / Math.max(1f, shownTarget.getMaxHealth()));
        float health = animate("health" + shownTarget.getId(), part, part);
        Ui.round(context, e.x + 36, e.y + 23, w - 44, 5, 3, Ui.off());
        if (health > 0.02f) Ui.round(context, e.x + 36, e.y + 23, (w - 44) * health, 5, 3, Ui.accent());
        context.getMatrices().popMatrix();
    }

    private static void effects(DrawContext context, MinecraftClient client, boolean editing) {
        List<StatusEffectInstance> list = new ArrayList<>();
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            if (effect.shouldShowIcon()) list.add(effect);
        }
        if (list.isEmpty() && !editing) return;
        Element e = Element.EFFECTS;
        int h = 27 + Math.max(1, list.size()) * 15;
        place(e, context, 136, h, context.getScaledWindowWidth() - 142, context.getScaledWindowHeight() / 3);
        panel(context, e, "potion", "Potions");
        if (list.isEmpty()) Ui.text(context, "Speed II   1:30", e.x + 8, e.y + 27, Ui.dim());
        int y = e.y + 24;
        for (StatusEffectInstance effect : list) {
            String name = effect.getEffectType().value().getName().getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            while (name.length() > 3 && Ui.width(name) > 110 - Ui.width(time)) name = name.substring(0, name.length() - 1);
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, InGameHud.getEffectTexture(effect.getEffectType()),
                    e.x + 7, y + 1, 11, 11);
            Ui.text(context, name, e.x + 21, y + 3, Ui.text());
            Ui.text(context, time, e.x + 129 - Ui.width(time), y + 3, seconds < 10 && !effect.isInfinite() ? 0xFFFF5C66 : Ui.dim());
            y += 15;
        }
    }

    /** A card with an icon, a title, three dots and a line under them. */
    private static void panel(DrawContext context, Element e, String icon, String title) {
        Ui.panel(context, e.x, e.y, e.w, e.h, 8, back());
        Ui.icon(context, icon, e.x + 8, e.y + 6, 10, Ui.text());
        Ui.text(context, title, e.x + 23, e.y + 7, Ui.text());
        for (int i = 0; i < 3; i++) Ui.round(context, e.x + e.w - 17 + i * 4, e.y + 10, 2, 2, 1, Ui.dim());
        context.fill(e.x + 1, e.y + 21, e.x + e.w - 1, e.y + 22, 0x24FFFFFF);
    }

    public static String keyName(int code) {
        if (code >= Binds.MOUSE) return "Mouse " + (code - Binds.MOUSE + 1);
        return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
    }

    private static void binds(DrawContext context, boolean editing) {
        List<Module> list = new ArrayList<>();
        int w = 120;
        for (Module module : Module.values()) {
            if (module.key < 0) continue;
            list.add(module);
            w = Math.max(w, Ui.width(module.title) + Ui.width(keyName(module.key)) + 28);
        }
        if (list.isEmpty() && !editing) return;
        Element e = Element.BINDS;
        int h = 27 + Math.max(1, list.size()) * 13;
        place(e, context, w, h, context.getScaledWindowWidth() - w - 6, 60);
        panel(context, e, "keys", "Keybinds");
        if (list.isEmpty()) Ui.text(context, "Example Module   E", e.x + 8, e.y + 27, Ui.dim());
        int y = e.y + 26;
        for (Module module : list) {
            String key = keyName(module.key);
            float on = animate("bind" + module, module.enabled ? 1 : 0, module.enabled ? 1 : 0);
            Ui.text(context, module.title, e.x + 8, y, Ui.mix(Ui.dim(), Ui.text(), on));
            Ui.text(context, key, e.x + w - 8 - Ui.width(key), y, Ui.mix(Ui.dim(), Ui.accent(), on));
            y += 13;
        }
    }

    private static void armor(DrawContext context, MinecraftClient client, boolean editing) {
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty()) items.add(stack);
        }
        if (items.isEmpty() && editing) {
            items = List.of(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS));
        }
        if (items.isEmpty()) return;
        Element e = Element.ARMOR;
        int w = items.size() * 18 + 6;
        place(e, context, w, 22, context.getScaledWindowWidth() / 2 + 96, context.getScaledWindowHeight() - 23);
        Ui.panel(context, e.x, e.y, w, 22, 7, back());
        int x = e.x + 4;
        for (ItemStack stack : items) {
            context.drawItem(stack, x, e.y + 3);
            context.drawStackOverlay(client.textRenderer, stack, x, e.y + 3);
            x += 18;
        }
    }

    private static void crosshair(DrawContext context, int cx, int cy, int color) {
        int size = 3 + Module.CROSSHAIR.setting(1) * 2;
        switch (Module.CROSSHAIR.setting(0)) {
            case 1 -> context.fill(cx - size / 3, cy - size / 3, cx + size / 3 + 1, cy + size / 3 + 1, color);
            case 2 -> {
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    int x = cx + (int) Math.round(Math.cos(a) * size);
                    int y = cy + (int) Math.round(Math.sin(a) * size);
                    context.fill(x, y, x + 1, y + 1, color);
                }
                context.fill(cx, cy, cx + 1, cy + 1, color);
            }
            case 3 -> {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        int x = cx + sx * size;
                        int y = cy + sy * size;
                        context.fill(Math.min(x, x - sx * 3), y, Math.max(x, x - sx * 3) + 1, y + 1, color);
                        context.fill(x, Math.min(y, y - sy * 3), x + 1, Math.max(y, y - sy * 3) + 1, color);
                    }
                }
            }
            default -> {
                context.fill(cx - size - 4, cy, cx - 3, cy + 1, color);
                context.fill(cx + 4, cy, cx + size + 5, cy + 1, color);
                context.fill(cx, cy - size - 4, cx + 1, cy - 3, color);
                context.fill(cx, cy + 4, cx + 1, cy + size + 5, color);
            }
        }
    }
}
