package dev.furaito;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;

/** Animations on top of the game's own menus: a fade when they open and a spinner while connecting. */
public final class Screens {
    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            // The way back from the ordinary menu.
            if (screen instanceof TitleScreen) {
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(ButtonWidget.builder(
                        Text.literal("Меню Furaito"), button -> {
                            MainMenu.vanilla = false;
                            Ui.setOption("mainmenu", 0);
                            Config.save();
                            client.setScreen(new MainMenu());
                        }).dimensions(6, 6, 100, 20).build());
            }
            if (screen instanceof Page || screen instanceof ClickGui || screen instanceof HudEditor
                    || screen instanceof ChatScreen || screen instanceof HandledScreen<?>) return;
            long opened = System.currentTimeMillis();
            boolean loading = screen instanceof ConnectScreen || screen instanceof LevelLoadingScreen;
            ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) -> {
                if (Ui.option("animations", 0, 2) == 1) return;
                if (loading) spinner(context, current.width / 2f, current.height / 2f - 80);
                float left = 1 - (System.currentTimeMillis() - opened) / 180f;
                if (left > 0) context.fill(0, 0, current.width, current.height, Ui.fade(0x90000000, left));
            });
        });
    }

    private static void spinner(DrawContext context, float x, float y) {
        double turn = System.currentTimeMillis() % 1100 / 1100.0;
        for (int i = 0; i < 9; i++) {
            double a = (turn - i * 0.07) * Math.PI * 2;
            float size = 5 - i * 0.35f;
            Ui.round(context, x + (float) Math.cos(a) * 13 - size / 2, y + (float) Math.sin(a) * 13 - size / 2,
                    size, size, size / 2, Ui.fade(Ui.accent(), 1 - i * 0.1f));
        }
    }
}
