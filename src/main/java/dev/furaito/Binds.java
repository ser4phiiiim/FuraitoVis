package dev.furaito;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/** Keys and mouse buttons that send a chat message or a command, and the button in the pause menu. */
public final class Binds {
    /** Mouse buttons are stored as this number plus the GLFW button. */
    public static final int MOUSE = 1000;
    private static final String PREFIX = "opt.macro.";
    private static final Set<String> HELD = new HashSet<>();

    public static final int MAX_STEPS = 8;
    private static final java.util.ArrayDeque<String> QUEUE = new java.util.ArrayDeque<>();
    private static int pause;

    private static void send(MinecraftClient client, String text) {
        if (text.startsWith("/") && text.length() > 1) client.player.networkHandler.sendChatCommand(text.substring(1));
        else if (!text.isEmpty() && !text.startsWith("/")) client.player.networkHandler.sendChatMessage(text);
    }

    public static boolean down(MinecraftClient client, int code) {
        long window = GLFW.glfwGetCurrentContext();
        if (code >= MOUSE) return GLFW.glfwGetMouseButton(window, code - MOUSE) == GLFW.GLFW_PRESS;
        return code > 0 && GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
    }

    public static String macro(int code) {
        return Config.extra.getProperty(PREFIX + code, "");
    }

    public static void setMacro(int code, String text) {
        if (text.isEmpty()) Config.extra.remove(PREFIX + code);
        else Config.extra.setProperty(PREFIX + code, text);
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof GameMenuScreen)) return;
            net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(ButtonWidget.builder(
                    Text.literal("Keybinds"), button -> client.setScreen(new BindScreen(screen)))
                    .dimensions(width / 2 - 102, height - 28, 204, 20).build());
        });
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null) QUEUE.clear();
        // Half a second between the steps, so that servers do not take it for spam.
        if (pause > 0) pause--;
        else if (!QUEUE.isEmpty()) {
            send(client, QUEUE.poll());
            pause = 10;
        }
        for (String name : Config.extra.stringPropertyNames()) {
            if (!name.startsWith(PREFIX)) continue;
            int code;
            try {
                code = Integer.parseInt(name.substring(PREFIX.length()));
            } catch (NumberFormatException e) {
                continue;
            }
            if (!down(client, code)) HELD.remove(name);
            // Only a new press outside of menus and chat sends anything.
            else if (HELD.add(name) && client.currentScreen == null && client.player != null) {
                for (String step : Config.extra.getProperty(name, "").split("\n")) {
                    if (!step.isBlank() && QUEUE.size() < MAX_STEPS * 2) QUEUE.add(step.trim());
                }
            }
        }
    }
}
