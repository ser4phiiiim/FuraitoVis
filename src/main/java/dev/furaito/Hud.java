package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;

public final class Hud {
    private static final int BACK = 0xCC0A1018;
    private static final int WHITE = 0xFFEEF4FB;

    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    private static boolean wasAttacking = false;

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        int cx = width / 2;
        int cy = height / 2;
        int accent = Config.accent();

        if (client.options.getPerspective().isFirstPerson() && client.currentScreen == null) {
            // The real centre of the window: width / 2 is half a pixel off on odd sizes.
            float scale = (float) client.getWindow().getScaleFactor();
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(client.getWindow().getFramebufferWidth() / (2f * scale) - 0.5f,
                    client.getWindow().getFramebufferHeight() / (2f * scale) - 0.5f);
            if (Module.CROSSHAIR.enabled) crosshair(context, 0, 0, accent);
            if (Module.HIT_MARKER.enabled && System.currentTimeMillis() - Effects.hitTime < 250) {
                for (int d = 3; d <= 6; d++) {
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) context.fill(sx * d, sy * d, sx * d + 1, sy * d + 1, WHITE);
                    }
                }
            }
            context.getMatrices().popMatrix();
        }

        if (Module.WATERMARK.enabled) watermark(context, client, accent);

        boolean attacking = client.options.attackKey.isPressed();
        long now = System.currentTimeMillis();
        if (attacking && !wasAttacking) CLICKS.add(now);
        wasAttacking = attacking;
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();

        int row = Module.WATERMARK.enabled ? 26 : 6;
        if (Module.COORDS.enabled) {
            row = label(context, client, row, "XYZ " + client.player.getBlockX() + " " + client.player.getBlockY() + " "
                    + client.player.getBlockZ() + "  " + client.player.getHorizontalFacing().asString());
        }
        if (Module.SPEED.enabled) row = label(context, client, row, String.format("%.1f бл/с", Effects.speed));
        if (Module.CLOCK.enabled) row = label(context, client, row, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (Module.CPS.enabled) label(context, client, row, CLICKS.size() + " CPS");

        if (Module.ARMOR.enabled) {
            int x = cx + 98;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = client.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                context.drawItem(stack, x, height - 20);
                context.drawStackOverlay(client.textRenderer, stack, x, height - 20);
                x += 18;
            }
        }

        if (Module.BIND_LIST.enabled) binds(context, client, width, accent);

        if (Module.KEYSTROKES.enabled) {
            int y = height - 80;
            key(context, client, "W", client.options.forwardKey, 28, y, 20);
            key(context, client, "A", client.options.leftKey, 6, y + 22, 20);
            key(context, client, "S", client.options.backKey, 28, y + 22, 20);
            key(context, client, "D", client.options.rightKey, 50, y + 22, 20);
            key(context, client, "LMB", client.options.attackKey, 6, y + 44, 31);
            key(context, client, "SPACE", client.options.jumpKey, 39, y + 44, 31);
        }

        if (Module.TARGET.enabled && client.targetedEntity instanceof LivingEntity target) {
            int x = cx + 20;
            int y = cy + 20;
            String name = target.getName().getString();
            String hp = String.format("%.0f HP", target.getHealth());
            int w = Math.max(110, client.textRenderer.getWidth(name + "  " + hp) + 16);
            context.fill(x, y, x + w, y + 28, BACK);
            context.drawTextWithShadow(client.textRenderer, name, x + 6, y + 6, WHITE);
            context.drawTextWithShadow(client.textRenderer, hp, x + w - 6 - client.textRenderer.getWidth(hp), y + 6, accent);
            float part = Math.min(1f, target.getHealth() / Math.max(1f, target.getMaxHealth()));
            context.fill(x + 6, y + 19, x + w - 6, y + 23, 0xFF2A3A4F);
            context.fill(x + 6, y + 19, x + 6 + (int) ((w - 12) * part), y + 23, accent);
        }

        if (Module.EFFECTS.enabled) {
            int y = height / 3;
            for (StatusEffectInstance effect : client.player.getStatusEffects()) {
                if (!effect.shouldShowIcon()) continue;
                String name = effect.getEffectType().value().getName().getString();
                if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
                int seconds = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
                context.fill(width - 130, y, width - 6, y + 14, BACK);
                context.drawTextWithShadow(client.textRenderer, name, width - 125, y + 3, WHITE);
                context.drawTextWithShadow(client.textRenderer, time, width - 11 - client.textRenderer.getWidth(time), y + 3, accent);
                y += 16;
            }
        }
    }

    public static String keyName(int code) {
        return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
    }

    private static void binds(DrawContext context, MinecraftClient client, int width, int accent) {
        int y = 60;
        for (Module module : Module.values()) {
            if (module.key < 0) continue;
            if (y == 60) {
                context.fill(width - 130, y, width - 6, y + 14, BACK);
                context.fill(width - 130, y + 13, width - 6, y + 14, accent);
                context.drawTextWithShadow(client.textRenderer, "Бинды", width - 125, y + 3, WHITE);
                y += 15;
            }
            String key = keyName(module.key);
            context.fill(width - 130, y, width - 6, y + 14, BACK);
            context.drawTextWithShadow(client.textRenderer, module.title, width - 125, y + 3, module.enabled ? accent : 0xFF8FA3BA);
            context.drawTextWithShadow(client.textRenderer, key, width - 11 - client.textRenderer.getWidth(key), y + 3, WHITE);
            y += 14;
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

    private static void watermark(DrawContext context, MinecraftClient client, int accent) {
        PlayerListEntry entry = client.getNetworkHandler() == null ? null
                : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        String[] all = {
                "Furaito",
                client.getCurrentFps() + " FPS",
                (entry == null ? 0 : entry.getLatency()) + " ms",
                client.player.getName().getString(),
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                client.player.getBlockX() + " " + client.player.getBlockY() + " " + client.player.getBlockZ(),
                client.getCurrentServerEntry() == null ? "Одиночная игра" : client.getCurrentServerEntry().address
        };
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < all.length; i++) {
            if (Module.WATERMARK.setting(i) == 0) continue;
            if (line.length() > 0) line.append("  |  ");
            line.append(all[i]);
        }
        if (line.length() == 0) return;
        int w = client.textRenderer.getWidth(line.toString());
        context.fill(6, 6, 6 + w + 16, 22, BACK);
        context.fill(6, 6, 8, 22, accent);
        context.drawTextWithShadow(client.textRenderer, line.toString(), 14, 10, WHITE);
    }

    private static int label(DrawContext context, MinecraftClient client, int y, String text) {
        context.fill(6, y, 14 + client.textRenderer.getWidth(text), y + 14, BACK);
        context.drawTextWithShadow(client.textRenderer, text, 10, y + 3, WHITE);
        return y + 16;
    }

    private static void key(DrawContext context, MinecraftClient client, String label, KeyBinding key, int x, int y, int w) {
        boolean down = key.isPressed();
        context.fill(x, y, x + w, y + 20, down ? Config.accent() : BACK);
        context.drawText(client.textRenderer, label, x + (w - client.textRenderer.getWidth(label)) / 2, y + 6,
                down ? 0xFF06221B : WHITE, false);
    }
}
