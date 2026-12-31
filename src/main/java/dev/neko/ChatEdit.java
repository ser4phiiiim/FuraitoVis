package dev.neko;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;

/** While the chat is open the HUD and the hands can be dragged with the mouse. */
public final class ChatEdit {
    private static Hud.Element dragged;
    /** The hand being dragged: 1 right, -1 left, 0 none. */
    private static int hand;
    private static double startX;
    private static double startY;
    private static double[] from;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            dragged = null;
            hand = 0;
            ScreenMouseEvents.allowMouseClick(screen).register((current, click) ->
                    !press(current, click.x(), click.y(), click.button()));
            ScreenMouseEvents.allowMouseRelease(screen).register((current, click) -> {
                release();
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((current, x, y, horizontal, vertical) ->
                    !scroll(current, x, y, vertical));
            ScreenEvents.remove(screen).register(current -> release());
            ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) ->
                    frame(current, context, mouseX, mouseY));
        });
    }

    /** True when the click was taken by the HUD. */
    private static boolean press(Screen screen, double x, double y, int button) {
        // The line where the message is typed stays untouched.
        if (y > screen.height - 16) return false;
        Hud.Element[] elements = Hud.Element.values();
        for (int i = elements.length - 1; i >= 0; i--) {
            Hud.Element e = elements[i];
            if (!e.contains(x, y)) continue;
            if (button == 1) {
                e.reset();
                Config.save();
            } else if (button == 0) {
                dragged = e;
                startX = x - e.x;
                startY = y - e.y;
            }
            return true;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.options.getPerspective().isFirstPerson() || y < screen.height * 0.55) {
            return false;
        }
        int side = x > screen.width * 0.6 ? 1 : x < screen.width * 0.4 ? -1 : 0;
        if (side == 0) return false;
        boolean right = side > 0;
        if (button == 1) {
            Config.extra.remove("opt.hand." + (right ? "right" : "left"));
            Config.extra.remove("opt.hand.size." + (right ? "right" : "left"));
            Config.save();
        } else if (button == 0) {
            hand = side;
            startX = x;
            startY = y;
            from = Hands.offset(right);
        }
        // Not taken away from the chat: links under the hand still work.
        return false;
    }

    /** The wheel over the scoreboard, the bossbar or a hand changes its size. */
    private static boolean scroll(Screen screen, double x, double y, double amount) {
        double by = Math.signum(amount) * 0.1;
        for (Hud.Element e : Hud.Element.values()) {
            if (!e.scalable() || !e.contains(x, y)) continue;
            e.resize(by);
            Config.save();
            return true;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.options.getPerspective().isFirstPerson() || y < screen.height * 0.55) return false;
        if (x < screen.width * 0.6 && x > screen.width * 0.4) return false;
        // The chat history is on the left, its own wheel stays there unless the pointer is low.
        if (x < screen.width * 0.4 && y < screen.height * 0.75) return false;
        Hands.resize(x > screen.width * 0.5, by);
        Config.save();
        return true;
    }

    private static void release() {
        if (dragged != null || hand != 0) Config.save();
        dragged = null;
        hand = 0;
    }

    private static void frame(Screen screen, DrawContext context, int mouseX, int mouseY) {
        if (dragged != null) {
            int x = (int) (mouseX - startX);
            int y = (int) (mouseY - startY);
            dragged.move(x, y, screen.width, screen.height);
        } else if (hand != 0) {
            // At the depth of the hand one screen height is about one block.
            double block = 1.0 / screen.height;
            Hands.setOffset(hand > 0, from[0] + (mouseX - startX) * block, from[1] - (mouseY - startY) * block);
        }
        for (Hud.Element e : Hud.Element.values()) {
            if (e != dragged && (dragged != null || !e.contains(mouseX, mouseY))) continue;
            int color = Config.accent();
            context.fill(e.x - 2, e.y - 2, e.x + e.w + 2, e.y - 1, color);
            context.fill(e.x - 2, e.y + e.h + 1, e.x + e.w + 2, e.y + e.h + 2, color);
            context.fill(e.x - 2, e.y - 1, e.x - 1, e.y + e.h + 1, color);
            context.fill(e.x + e.w + 1, e.y - 1, e.x + e.w + 2, e.y + e.h + 1, color);
        }
        Ui.centered(context, "Тяни HUD или руки мышкой, колесо меняет размер рук, скорборда и боссбара, ПКМ сброс", screen.width / 2, 4, 0x90FFFFFF);
    }
}
