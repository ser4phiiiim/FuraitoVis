package dev.furaito;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.screen.world.WorldIcon;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.network.NetworkingBackend;
import net.minecraft.text.Text;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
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
    private final Map<String, WorldIcon> icons = new HashMap<>();
    private final Map<String, byte[]> iconData = new HashMap<>();

    public ServerScreen(Screen parent) {
        super("Серверы");
        this.parent = parent;
    }

    @Override
    protected void init() {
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
    protected boolean fullScreen() {
        return true;
    }

    private static final int CARD_W = 150;
    private static final int CARD_H = 132;

    @Override
    protected void draw(DrawContext context) {
        float cx = vw / 2;
        Ui.centered(context, form ? editing == null ? "Новый сервер" : "Изменить сервер" : "Серверы",
                (int) cx, 18, Ui.fade(0xFFFFFFFF, appear(0)));
        if (form) {
            Ui.glass(context, cx - 160, 44, 320, 130, 12, Ui.window());
            drawForm(context);
            return;
        }
        int columns = Math.max(1, Math.min(5, (int) ((vw - 30) / (CARD_W + 10))));
        float left = cx - (columns * (CARD_W + 10) - 10) / 2f;
        float top = 40;
        float bottom = vh - 36;
        int count = servers.size();
        int rows = (count + columns) / columns;
        maxScroll = Math.max(0, rows * (CARD_H + 10) - (bottom - top) + 8);
        float offset = animate("scroll", scroll);

        context.enableScissor(0, (int) top - 4, (int) vw, (int) bottom);
        for (int i = 0; i <= count; i++) {
            float x = left + (i % columns) * (CARD_W + 10);
            float y = top + (i / columns) * (CARD_H + 10) - offset;
            if (y + CARD_H < top || y > bottom) continue;
            float p = appear(Math.min(i, 12) * 45);
            boolean hover = over(x, y, CARD_W, CARD_H) && over(0, top, vw, bottom - top);
            float glow = animate("card" + i, hover ? 1 : 0);
            y += (1 - p) * 24 - glow * 3;
            Ui.glass(context, x, y, CARD_W, CARD_H, 12, Ui.fade(Ui.mix(0x58101420, 0x48FFFFFF, glow), p));
            if (i == count) {
                Ui.round(context, x + CARD_W / 2f - 18, y + 36, 36, 36, 18, Ui.fade(Ui.accent(), p));
                Ui.centered(context, "+", (int) x + CARD_W / 2, (int) y + 50, Ui.onAccent());
                Ui.centered(context, "Добавить сервер", (int) x + CARD_W / 2, (int) y + 86, Ui.fade(0xFFFFFFFF, p));
                if (hover) hit(x, y, CARD_W, CARD_H, () -> edit(null));
                continue;
            }
            card(context, servers.get(i), (int) x, (int) y, p, glow, hover);
        }
        context.disableScissor();

        button(context, "Назад", cx - 147, vh - 28, 80, false, () -> client.setScreen(parent));
        button(context, "Обновить", cx - 61, vh - 28, 80, true, this::reload);
        button(context, "Обычный список", cx + 25, vh - 28, 122, false, () -> client.setScreen(new MultiplayerScreen(parent)));
    }

    private void card(DrawContext context, ServerInfo info, int x, int y, float p, float glow, boolean hover) {
        int mid = x + CARD_W / 2;
        WorldIcon icon = icon(info);
        if (icon != null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, icon.getTextureId(), mid - 24, y + 10, 0, 0, 48, 48, 48, 48, 48, 48,
                    Ui.fade(-1, p));
        } else {
            Ui.round(context, mid - 24, y + 10, 48, 48, 12, Ui.fade(0x40FFFFFF, p));
            Ui.centered(context, info.name.isEmpty() ? "?" : info.name.substring(0, 1).toUpperCase(Locale.ROOT), mid, y + 30,
                    Ui.fade(0xFFFFFFFF, p));
        }
        Ui.centered(context, cut(info.name, CARD_W - 16), mid, y + 64, Ui.fade(0xFFFFFFFF, p));
        String motd = info.label == null ? "" : info.label.getString().replaceAll("§.", "");
        String[] lines = motd.split("\\n");
        for (int i = 0; i < Math.min(2, lines.length); i++) {
            Ui.centered(context, cut(lines[i].replaceAll("\\s+", " ").trim(), CARD_W - 16), mid, y + 79 + i * 11, Ui.fade(0xB0FFFFFF, p));
        }
        String online = info.playerCountLabel == null ? "" : info.playerCountLabel.getString().replaceAll("§.", "");
        Ui.text(context, cut(online, 90), x + 10, y + CARD_H - 17, Ui.fade(0xFFFFFFFF, p));
        String ms = info.ping >= 0 ? info.ping + " мс" : info.ping == -2 ? "..." : "нет связи";
        Ui.text(context, ms, x + CARD_W - 10 - Ui.width(ms), y + CARD_H - 17,
                Ui.fade(info.ping >= 0 ? Ui.accent() : 0xB0FFFFFF, p));
        if (!hover) return;
        hit(x, y, CARD_W, CARD_H, () -> join(info));
        button(context, "Изм.", x + 6, y + 6, 30, false, () -> edit(info));
        button(context, deleting == info ? "!" : "X", x + CARD_W - 24, y + 6, 18, deleting == info, () -> {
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

    /** The picture the server sent with its answer, or null. */
    private WorldIcon icon(ServerInfo info) {
        byte[] data = info.getFavicon();
        if (data == null) return null;
        WorldIcon icon = icons.get(info.address);
        if (icon != null && iconData.get(info.address) == data) return icon;
        try {
            if (icon == null) {
                icon = WorldIcon.forServer(client.getTextureManager(), info.address);
                icons.put(info.address, icon);
            }
            iconData.put(info.address, data);
            icon.load(NativeImage.read(new ByteArrayInputStream(data)));
            return icon;
        } catch (IOException | RuntimeException e) {
            icons.remove(info.address);
            icon.close();
            info.setFavicon(null);
            return null;
        }
    }

    private void drawForm(DrawContext context) {
        float x = vw / 2 - 140;
        field(context, "name", "Название", x, 56, 280);
        field(context, "address", "Адрес (Ctrl+V вставить)", x, 82, 280);
        button(context, "Сохранить", x, 112, 136, true, () -> {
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
        button(context, "Зайти без сохранения", x + 144, 112, 136, false, () -> {
            String address = value("address").trim();
            join(new ServerInfo(address, address, ServerInfo.ServerType.OTHER));
        });
        button(context, "Отмена", x, 138, 280, false, () -> form = false);
    }

    @Override
    public void tick() {
        pinger.tick();
    }

    @Override
    public void removed() {
        pinger.cancel();
        icons.values().forEach(WorldIcon::close);
        icons.clear();
        iconData.clear();
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
