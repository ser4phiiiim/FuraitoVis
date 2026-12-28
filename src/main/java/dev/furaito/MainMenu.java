package dev.furaito;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

public class MainMenu extends Page {
    /** The player asked for the ordinary menu; kept until the game is closed. */
    public static boolean vanilla;

    public MainMenu() {
        super("Furaito");
    }

    @Override
    protected void draw(DrawContext context) {
        Ui.icon(context, "plane", W / 2 - 16, 16, 32, Ui.accent());
        Ui.centered(context, "Furaito Visuals", W / 2, 54, Ui.text());
        Ui.centered(context, "Привет, " + name(), W / 2, 68, Ui.dim());

        float x = W / 2f - 100;
        button(context, "Одиночная игра", x, 86, 200, true, () -> leave(() -> client.setScreen(new SelectWorldScreen(this))));
        button(context, "Сетевая игра", x, 110, 200, true, () -> leave(() -> client.setScreen(new ServerScreen(this))));
        button(context, "Друзья и конфиги", x, 134, 200, false, () -> leave(() -> client.setScreen(new SocialScreen(this))));
        button(context, "Меню Furaito", x, 158, 98, false, () -> leave(() -> client.setScreen(new ClickGui())));
        button(context, "Настройки", x + 102, 158, 98, false, () -> leave(() -> client.setScreen(new OptionsScreen(this, client.options))));
        button(context, "Обычное меню", x, 182, 98, false, () -> {
            vanilla = true;
            leave(() -> client.setScreen(new TitleScreen()));
        });
        button(context, "Выйти", x + 102, 182, 98, false, () -> client.scheduleStop());
        Ui.centered(context, "Minecraft 1.21.11", W / 2, H - 16, Ui.dim());
    }

    private String name() {
        String name = Config.extra.getProperty("opt.name", "");
        return name.isEmpty() ? client.getSession().getUsername() : name;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
