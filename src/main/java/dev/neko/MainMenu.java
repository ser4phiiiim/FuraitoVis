package dev.neko;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.world.WorldIcon;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MainMenu extends Page {
    /** The player asked for the ordinary menu; kept until the game is closed. */
    public static boolean vanilla;

    private ServerList servers;
    private WorldIcon icon;

    public MainMenu() {
        super("Neko");
    }

    @Override
    protected void init() {
        servers = new ServerList(client);
        servers.loadFile();
    }

    @Override
    protected boolean fullScreen() {
        return true;
    }

    @Override
    protected void draw(DrawContext context) {
        Dots.draw(context, (int) vw, (int) vh);
        topbar(context, 0, this);
        LocalDateTime time = LocalDateTime.now();

        // The character stands in the middle with its name above.
        float p = appear(80);
        int who = Module.ANIME_MODEL.setting(0);
        if (who >= AnimeModel.FIRST_PLUS && !Cloud.plus) who = 0;
        float bob = (float) Math.sin(System.currentTimeMillis() / 900.0) * 2;
        Preview.doll(context, who, vw / 2, vh / 2 + 24 + (1 - p) * 30 + bob, 3.2f);
        String tag = playerName();
        float tw = Ui.width(tag) + 20;
        Ui.glass(context, vw / 2 - tw / 2, vh / 2 - 118 + bob, tw, 18, 7, Ui.fade(0x70101420, p));
        Ui.centered(context, tag, (int) (vw / 2), (int) (vh / 2 - 113 + bob), Ui.fade(0xFFFFFFFF, p));

        float left = 12 - (1 - appear(160)) * 60;
        clock(context, left, vh - 132, time);
        tile(context, "bg", left, vh - 86, 172, Backgrounds.selected().title, "Сменить фон",
                () -> client.setScreen(new BackgroundScreen(this)));
        tile(context, "menu", left, vh - 50, 84, "Меню Neko", "настройки", () -> client.setScreen(new ClickGui()));
        tile(context, "vanilla", left + 88, vh - 50, 84, "Обычное", "меню", () -> {
            vanilla = true;
            client.setScreen(new TitleScreen());
        });
        quick(context, vw - 202 + (1 - appear(160)) * 60, vh - 140);
    }

    private void clock(DrawContext context, float x, float y, LocalDateTime time) {
        Ui.glass(context, x, y, 172, 42, 10, 0x60101420);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x + 10, y + 11);
        context.getMatrices().scale(2.4f, 2.4f);
        Ui.text(context, time.format(DateTimeFormatter.ofPattern("HH:mm")), 0, 0, 0xFFFFFFFF);
        context.getMatrices().popMatrix();
        String hello = time.getHour() < 5 ? "Доброй ночи" : time.getHour() < 12 ? "Доброе утро"
                : time.getHour() < 18 ? "Добрый день" : "Добрый вечер";
        Ui.text(context, hello, (int) x + 82, (int) y + 11, 0xFFFFFFFF);
        Ui.text(context, "Minecraft 1.21.11", (int) x + 82, (int) y + 23, 0x90FFFFFF);
    }

    private void tile(DrawContext context, String key, float x, float y, float w, String title, String under, Runnable action) {
        float glow = animate(key, over(x, y, w, 32) ? 1 : 0);
        y -= glow * 2;
        Ui.glass(context, x, y, w, 32, 9, Ui.mix(0x60101420, 0x50FFFFFF, glow));
        Ui.text(context, cut(title, (int) w - 16), (int) x + 9, (int) y + 7, 0xFFFFFFFF);
        Ui.text(context, under, (int) x + 9, (int) y + 19, 0x90FFFFFF);
        hit(x, y, w, 32, action);
    }

    /** The first server of the list, one click away. */
    private void quick(DrawContext context, float x, float y) {
        Ui.glass(context, x, y, 190, 128, 12, 0x68101420);
        ServerInfo server = servers != null && servers.size() > 0 ? servers.get(0) : null;
        Ui.text(context, "Быстрый вход", (int) x + 12, (int) y + 11, 0x90FFFFFF);
        if (icon == null && server != null && server.getFavicon() != null) {
            try {
                icon = WorldIcon.forServer(client.getTextureManager(), server.address);
                icon.load(net.minecraft.client.texture.NativeImage.read(new ByteArrayInputStream(server.getFavicon())));
            } catch (IOException | RuntimeException e) {
                server.setFavicon(null);
                icon.close();
                icon = null;
            }
        }
        if (icon != null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, icon.getTextureId(), (int) x + 12, (int) y + 26, 0, 0, 40, 40, 40, 40, 40, 40, -1);
        } else {
            Ui.round(context, x + 12, y + 26, 40, 40, 10, 0x30FFFFFF);
            Ui.icon(context, "globe", (int) x + 24, (int) y + 38, 16, 0xFFFFFFFF);
        }
        Ui.text(context, cut(server == null ? "Серверов нет" : server.name, 120), (int) x + 60, (int) y + 34, 0xFFFFFFFF);
        Ui.text(context, cut(server == null ? "добавь в списке" : server.address, 120), (int) x + 60, (int) y + 48, 0x90FFFFFF);
        boolean hover = over(x + 12, y + 76, 166, 24);
        Ui.round(context, x + 12, y + 76, 166, 24, 8, hover ? Ui.mix(Ui.accent(), 0xFFFFFFFF, 0.25f) : Ui.accent());
        Ui.centered(context, "Играть", (int) x + 95, (int) y + 84, Ui.onAccent());
        hit(x + 12, y + 76, 166, 24, () -> {
            if (server != null && ServerAddress.isValid(server.address)) {
                ConnectScreen.connect(this, client, ServerAddress.parse(server.address), server, false, null);
            } else client.setScreen(new ServerScreen(this));
        });
        button(context, "Миры", x + 12, y + 104, 81, false, () -> client.setScreen(new WorldScreen(this)));
        button(context, "Серверы", x + 97, y + 104, 81, false, () -> client.setScreen(new ServerScreen(this)));
    }

    @Override
    public void removed() {
        if (icon != null) icon.close();
        icon = null;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
