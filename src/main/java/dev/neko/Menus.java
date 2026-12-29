package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** The look of the game's own menus: a dark room with a soft glow, flat cards and thin sliders. */
public final class Menus {
    private static final Identifier GLOW = Identifier.of("neko", "textures/gui/glow.png");

    /** Only the menus of the game itself; inventories, chat and other mods stay as they are. */
    public static boolean restyles(Screen screen) {
        return Module.CUSTOM_MENUS.enabled && screen.getClass().getName().startsWith("net.minecraft.") && !(screen instanceof HandledScreen<?>)
                && !(screen instanceof ChatScreen) && !(screen instanceof DeathScreen);
    }

    public static Text heading(Text title) {
        return title.copy().styled(style -> style.withFont(Ui.TITLE_FONT));
    }

    public static void background(DrawContext context, int width, int height) {
        context.fill(0, 0, width, height, MinecraftClient.getInstance().world == null ? 0xFF141118 : 0xE0141118);
        glow(context, width / 4, height / 3, width * 3 / 4, 0x2A);
        glow(context, width * 4 / 5, height * 3 / 4, width / 2, 0x18);
    }

    private static void glow(DrawContext context, int x, int y, int size, int alpha) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, GLOW, x - size / 2, y - size / 2, 0, 0, size, size,
                128, 128, 128, 128, alpha << 24 | Config.accent() & 0xFFFFFF);
    }

    private static void plate(DrawContext context, ClickableWidget w) {
        boolean over = w.active && w.isSelected();
        Ui.round(context, w.getX(), w.getY(), w.getWidth(), w.getHeight(), 5, over ? 0x30FFFFFF : 0x18FFFFFF);
        Ui.round(context, w.getX() + 0.75f, w.getY() + 0.75f, w.getWidth() - 1.5f, w.getHeight() - 1.5f, 4.5f,
                over ? 0xF02A2532 : w.active ? 0xE61E1B25 : 0x90181620);
    }

    public static void button(DrawContext context, ClickableWidget widget) {
        plate(context, widget);
    }

    public static void slider(DrawContext context, ClickableWidget w, double value) {
        plate(context, w);
        context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, w.getMessage(),
                w.getX() + w.getWidth() / 2, w.getY() + 3, w.active ? 0xFFFFFFFF : 0xFF8B8B93);
        float x = w.getX() + 7;
        float y = w.getY() + w.getHeight() - 6;
        float room = w.getWidth() - 14;
        float at = (float) (room * value);
        Ui.round(context, x, y, room, 2.5f, 1.25f, 0xFF0D0B11);
        if (at > 1) Ui.round(context, x, y, at, 2.5f, 1.25f, Config.accent());
        Ui.round(context, x + at - 3, y - 1.75f, 6, 6, 3, 0xFFFFFFFF);
    }
}
