package dev.neko;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MainMenu extends Page {
    /** The player asked for the ordinary menu; kept until the game is closed. */
    public static boolean vanilla;

    public MainMenu() {
        super("Neko");
    }

    @Override
    protected boolean fullScreen() {
        return true;
    }

    @Override
    protected void draw(DrawContext context) {
        float cx = vw / 2;
        LocalDateTime time = LocalDateTime.now();
        String date = time.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru")));
        date = date.substring(0, 1).toUpperCase(Locale.ROOT) + date.substring(1);

        Dots.draw(context, (int) vw, (int) vh);
        float p = appear(0);
        float base = vh / 2 - 180;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, net.minecraft.util.Identifier.of("neko", "icon.png"),
                (int) cx - 22, (int) (base + 24 - (1 - p) * 8), 0, 0, 44, 44, 256, 256, 256, 256, Ui.fade(0xFFFFFFFF, p));
        Ui.title(context, "Neko Visuals", (int) cx - Ui.titleWidth("Neko Visuals") / 2, (int) base + 74, Ui.fade(0xFFFFFFFF, p));
        Ui.centered(context, date, (int) cx, (int) (base + 92 - (1 - p) * 10), Ui.fade(0xE6FFFFFF, p));
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(cx, base + 108 - (1 - p) * 16);
        context.getMatrices().scale(4, 4);
        Ui.centered(context, time.format(DateTimeFormatter.ofPattern("HH:mm")), 0, 0, Ui.fade(0xFFFFFFFF, p));
        context.getMatrices().popMatrix();
        String hello = time.getHour() < 5 ? "Доброй ночи" : time.getHour() < 12 ? "Доброе утро"
                : time.getHour() < 18 ? "Добрый день" : "Добрый вечер";
        Ui.centered(context, hello + ", " + name(), (int) cx, (int) base + 154, Ui.fade(0xD0FFFFFF, appear(80)));

        wide(context, 0, "Одиночная игра", base + 176, () -> client.setScreen(new SelectWorldScreen(this)));
        wide(context, 1, "Сетевая игра", base + 204, () -> client.setScreen(new ServerScreen(this)));
        wide(context, 2, "Друзья и конфиги", base + 232, () -> client.setScreen(new SocialScreen(this)));
        wide(context, 3, "Настройки", base + 260, () -> client.setScreen(new OptionsScreen(this, client.options)));

        float dockY = vh - 34 + (1 - appear(200)) * 30;
        Ui.glass(context, cx - 70, dockY - 4, 140, 32, 10, 0x50101420);
        dock(context, "sliders", "Меню Neko", cx - 64, dockY, () -> client.setScreen(new ClickGui()));
        dock(context, "eye", "Обычное меню", cx - 34, dockY, () -> {
            vanilla = true;
            client.setScreen(new TitleScreen());
        });
        dock(context, "gear", "Настройки", cx - 4, dockY, () -> client.setScreen(new OptionsScreen(this, client.options)));
        dock(context, "close", "Выйти из игры", cx + 40, dockY, () -> client.scheduleStop());

        backgroundCard(context, 10 - (1 - appear(240)) * 40, vh - 38);
        float right = vw - 140 + (1 - appear(240)) * 40;
        Ui.glass(context, right, vh - 38, 130, 30, 9, 0x50101420);
        Ui.round(context, right + 5, vh - 33, 20, 20, 6, Ui.accent());
        Ui.centered(context, name().substring(0, 1).toUpperCase(Locale.ROOT), (int) right + 15, (int) vh - 27, Ui.onAccent());
        Ui.text(context, cut(name(), 96), (int) right + 31, (int) vh - 32, 0xFFFFFFFF);
        Ui.text(context, "Minecraft 1.21.11", (int) right + 31, (int) vh - 21, 0xA0FFFFFF);
    }

    private void wide(DrawContext context, int index, String label, float y, Runnable action) {
        float p = appear(100 + index * 55);
        float w = 140;
        float x = vw / 2 - w / 2;
        float glow = animate("wide" + index, over(x, y, w, 23) ? 1 : 0);
        y += (1 - p) * 18;
        float grow = glow * 4;
        Ui.glass(context, x - grow, y - glow, w + grow * 2, 23 + glow * 2, 9,
                Ui.fade(Ui.mix(0x50101420, 0x60FFFFFF, glow), p));
        Ui.centered(context, label, (int) (vw / 2), (int) y + 7, Ui.fade(0xFFFFFFFF, p));
        hit(x, y, w, 23, action);
    }

    private void dock(DrawContext context, String icon, String hint, float x, float y, Runnable action) {
        float glow = animate("dock" + icon, over(x, y, 24, 24) ? 1 : 0);
        float lift = glow * 3;
        Ui.round(context, x, y - lift, 24, 24, 8, Ui.mix(0x20FFFFFF, 0x60FFFFFF, glow));
        Ui.icon(context, icon, (int) x + 6, (int) (y - lift) + 6, 12, 0xFFFFFFFF);
        if (glow > 0.05f) Ui.centered(context, hint, (int) (vw / 2), (int) y - 18, Ui.fade(0xFFFFFFFF, glow));
        hit(x, y, 24, 24, action);
    }

    private void backgroundCard(DrawContext context, float x, float y) {
        Backgrounds.Entry e = Backgrounds.selected();
        float glow = animate("bgcard", over(x, y, 130, 30) ? 1 : 0);
        Ui.glass(context, x, y, 130, 30, 9, Ui.mix(0x50101420, 0x60FFFFFF, glow));
        if (e.thumb != null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, e.thumb, (int) x + 4, (int) y + 4, 0, 0, 39, 22, 39, 22, 39, 22, -1);
        }
        Ui.text(context, cut(e.title, 78), (int) x + 48, (int) y + 6, 0xFFFFFFFF);
        Ui.text(context, "Сменить фон", (int) x + 48, (int) y + 17, 0xA0FFFFFF);
        hit(x, y, 130, 30, () -> client.setScreen(new BackgroundScreen(this)));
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
