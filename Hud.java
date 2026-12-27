package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;

public final class Hud {
    private static final int BACK = 0xCC0A1018;
    private static final int WHITE = 0xFFEEF4FB;

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        int cx = width / 2;
        int cy = height / 2;
        int accent = Config.accent();

        if (client.options.getPerspective().isFirstPerson() && client.currentScreen == null) {
            if (Module.CROSSHAIR.enabled) {
                context.fill(cx - 9, cy, cx - 4, cy + 1, accent);
                context.fill(cx + 5, cy, cx + 10, cy + 1, accent);
                context.fill(cx, cy - 9, cx + 1, cy - 4, accent);
                context.fill(cx, cy + 5, cx + 1, cy + 10, accent);
            }
            if (Module.HIT_MARKER.enabled && System.currentTimeMillis() - Effects.hitTime < 250) {
                for (int i = 4; i < 9; i++) {
                    context.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, accent);
                    context.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, accent);
                    context.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, accent);
                    context.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, accent);
                }
            }
        }

        if (Module.WATERMARK.enabled) {
            PlayerListEntry entry = client.getNetworkHandler() == null ? null
                    : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            int ping = entry == null ? 0 : entry.getLatency();
            String line = "Furaito  |  " + client.getCurrentFps() + " FPS  |  " + ping + " ms";
            int w = client.textRenderer.getWidth(line);
            context.fill(6, 6, 6 + w + 16, 22, BACK);
            context.fill(6, 6, 8, 22, accent);
            context.drawTextWithShadow(client.textRenderer, line, 14, 10, WHITE);
        }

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

    private static void key(DrawContext context, MinecraftClient client, String label, KeyBinding key, int x, int y, int w) {
        boolean down = key.isPressed();
        context.fill(x, y, x + w, y + 20, down ? Config.accent() : BACK);
        context.drawText(client.textRenderer, label, x + (w - client.textRenderer.getWidth(label)) / 2, y + 6,
                down ? 0xFF06221B : WHITE, false);
    }
}
