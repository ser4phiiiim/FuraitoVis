package dev.furaito;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.network.NetworkingBackend;
import net.minecraft.text.Text;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServerScreen extends Page {
    private static final ExecutorService PINGS = Executors.newFixedThreadPool(4, r -> {
        Thread thread = new Thread(r, "Furaito ping");
        thread.setDaemon(true);
        return thread;
    });

    private final Screen parent;
    private final MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
    private ServerList servers;
    /** The server in the form; null while a new one is added. */
    private ServerInfo editing;
    private boolean form;
    private ServerInfo deleting;

    public ServerScreen(Screen parent) {
        super("Серверы");
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        if (servers == null) reload();
    }

    private void reload() {
        servers = new ServerList(client);
        servers.loadFile();
        for (int i = 0; i < servers.size(); i++) ping(servers.get(i));
    }

    private void ping(ServerInfo info) {
        info.ping = -2;
        info.label = Text.literal("Проверяю...");
        info.playerCountLabel = Text.empty();
        PINGS.execute(() -> {
            try {
                pinger.add(info, () -> {}, () -> {}, NetworkingBackend.remote(client.options.shouldUseNativeTransport()));
            } catch (Exception e) {
                info.ping = -1;
                info.label = Text.literal("Не отвечает");
            }
        });
    }

    private void join(ServerInfo info) {
        if (!ServerAddress.isValid(info.address)) return;
        ConnectScreen.connect(this, client, ServerAddress.parse(info.address), info, false, null);
    }

    private void edit(ServerInfo info) {
        editing = info;
        form = true;
        set("name", info == null ? "" : info.name);
        set("address", info == null ? "" : info.address);
    }

    @Override
    protected void draw(DrawContext context) {
        header(context, form ? editing == null ? "Новый сервер" : "Изменить сервер" : "Серверы", parent);
        if (form) {
            drawForm(context);
            return;
        }
        int top = 34;
        int bottom = H - 36;
        int count = servers.size();
        maxScroll = Math.max(0, count * 36 - (bottom - top));
        context.enableScissor(0, top, W, bottom);
        for (int i = 0; i < count; i++) {
            ServerInfo info = servers.get(i);
            float y = top + i * 36 - scroll;
            // Rows outside the window are neither drawn nor clickable.
            if (y < top - 18 || y > bottom - 18) continue;
            boolean hover = over(8, y, W - 16, 33);
            Ui.round(context, 8, y, W - 16, 33, 8, hover ? Ui.cardHover() : Ui.card());
            Ui.text(context, cut(info.name, 180), 18, (int) y + 6, Ui.text());
            String motd = info.label == null ? "" : info.label.getString().replaceAll("§.", "").replaceAll("\\s+", " ").trim();
            Ui.text(context, cut(motd, 230), 18, (int) y + 19, Ui.dim());
            String online = info.playerCountLabel == null ? "" : info.playerCountLabel.getString().replaceAll("§.", "");
            Ui.text(context, online, W - 70 - Ui.width(online), (int) y + 6, Ui.text());
            String ms = info.ping >= 0 ? info.ping + " мс" : info.ping == -2 ? "..." : "нет связи";
            Ui.text(context, ms, W - 70 - Ui.width(ms), (int) y + 19, info.ping >= 0 ? Ui.accent() : Ui.dim());
            hit(8, y, W - 16, 33, () -> join(info));
            button(context, "Изм.", W - 62, y + 6, 30, false, () -> edit(info));
            button(context, deleting == info ? "!" : "X", W - 30, y + 6, 18, deleting == info, () -> {
                // The second click confirms.
                if (deleting != info) {
                    deleting = info;
                } else {
                    servers.remove(info);
                    servers.saveFile();
                    deleting = null;
                }
            });
        }
        context.disableScissor();
        if (count == 0) Ui.centered(context, "Тут пока пусто, добавь сервер", W / 2, 100, Ui.dim());
        button(context, "Добавить", 8, H - 28, 90, true, () -> edit(null));
        button(context, "Обновить", 102, H - 28, 90, false, this::reload);
        button(context, "Обычный список", 196, H - 28, 110, false, () -> client.setScreen(new MultiplayerScreen(parent)));
    }

    private void drawForm(DrawContext context) {
        field(context, "name", "Название", 60, 56, 280);
        field(context, "address", "Адрес (Ctrl+V вставить)", 60, 82, 280);
        button(context, "Сохранить", 60, 112, 136, true, () -> {
            String address = value("address").trim();
            if (!ServerAddress.isValid(address)) return;
            String name = value("name").isBlank() ? address : value("name");
            if (editing == null) {
                editing = new ServerInfo(name, address, ServerInfo.ServerType.OTHER);
                servers.add(editing, false);
            } else {
                editing.name = name;
                editing.address = address;
            }
            servers.saveFile();
            ping(editing);
            form = false;
        });
        button(context, "Зайти без сохранения", 204, 112, 136, false, () -> {
            String address = value("address").trim();
            join(new ServerInfo(address, address, ServerInfo.ServerType.OTHER));
        });
        button(context, "Отмена", 60, 138, 280, false, () -> form = false);
    }

    @Override
    public void tick() {
        pinger.tick();
    }

    @Override
    public void removed() {
        pinger.cancel();
    }

    @Override
    public void close() {
        leave(() -> client.setScreen(parent));
    }
}
