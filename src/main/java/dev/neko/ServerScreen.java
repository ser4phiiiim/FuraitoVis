package dev.neko;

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
        Thread thread = new Thread(r, "Neko ping");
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

    private static final int CARD_H = 62;
    /** The main colour of every server's picture, used to tint its card. */
    private final Map<String, Integer> tints = new HashMap<>();

    @Override
    protected void draw(DrawContext context) {
        float cx = vw / 2;
        topbar(context, 2, parent);
        if (form) {
            Ui.centered(context, editing == null ? "Новый сервер" : "Изменить сервер", (int) cx, 38, 0xFFFFFFFF);
            Ui.glass(context, cx - 160, 52, 320, 122, 12, Ui.window());
            drawForm(context);
            return;
        }
        field(context, "search", "Поиск серверов", 16, 46, Math.min(240, vw - 330));
        float bx = 22 + Math.min(240, vw - 330);
        button(context, "+ Добавить", bx, 46, 82, true, () -> edit(null));
        button(context, "Обновить", bx + 88, 46, 70, false, this::reload);
        button(context, "Обычный список", bx + 164, 46, 110, false, () -> client.setScreen(new MultiplayerScreen(parent)));

        String query = value("search").toLowerCase(Locale.ROOT);
        java.util.List<ServerInfo> shown = new java.util.ArrayList<>();
        for (int i = 0; i < servers.size(); i++) {
            ServerInfo info = servers.get(i);
            if (info.name.toLowerCase(Locale.ROOT).contains(query) || info.address.toLowerCase(Locale.ROOT).contains(query)) shown.add(info);
        }
        int columns = Math.max(1, Math.min(5, (int) ((vw - 24) / 188)));
        float w = (vw - 32 - (columns - 1) * 8) / columns;
        float top = 76, bottom = vh - 8;
        maxScroll = Math.max(0, ((shown.size() + columns - 1) / columns) * (CARD_H + 8) - (bottom - top));
        float offset = animate("scroll", scroll);
        if (shown.isEmpty()) Ui.centered(context, "Серверов не нашлось", (int) cx, (int) (vh / 2), 0xFFFFFFFF);

        context.enableScissor(0, (int) top - 4, (int) vw, (int) bottom);
        for (int i = 0; i < shown.size(); i++) {
            float x = 16 + (i % columns) * (w + 8);
            float y = top + (i / columns) * (CARD_H + 8) - offset;
            if (y + CARD_H < top || y > bottom) continue;
            float p = appear(Math.min(i, 12) * 35);
            boolean hover = over(x, y, w, CARD_H) && over(0, top, vw, bottom - top);
            float glow = animate("card" + i, hover ? 1 : 0);
            y += (1 - p) * 20 - glow * 2;
            card(context, shown.get(i), (int) x, (int) y, (int) w, p, glow, hover);
        }
        context.disableScissor();
    }

    private void card(DrawContext context, ServerInfo info, int x, int y, int w, float p, float glow, boolean hover) {
        WorldIcon icon = icon(info);
        int tint = tints.getOrDefault(info.address, Config.accent() & 0xFFFFFF);
        if (glow > 0.02f) Ui.round(context, x - 1.5f, y - 1.5f, w + 3, CARD_H + 3, 11, Ui.fade(0xFF000000 | tint, glow));
        Ui.round(context, x, y, w, CARD_H, 10, Ui.fade(0xFF000000 | Ui.mix(0x12141C, tint, 0.38f + 0.15f * glow), p * 0.93f));
        if (icon != null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, icon.getTextureId(), x + 8, y + 11, 0, 0, 40, 40, 40, 40, 40, 40,
                    Ui.fade(-1, p));
        } else {
            Ui.round(context, x + 8, y + 11, 40, 40, 10, Ui.fade(0x40FFFFFF, p));
            Ui.centered(context, info.name.isEmpty() ? "?" : info.name.substring(0, 1).toUpperCase(Locale.ROOT), x + 28, y + 27,
                    Ui.fade(0xFFFFFFFF, p));
        }
        int tx = x + 55, room = w - 62;
        Ui.text(context, cut(info.name, room), tx, y + 7, Ui.fade(0xFFFFFFFF, p));
        String online = info.playerCountLabel == null ? "" : info.playerCountLabel.getString().replaceAll("§.", "");
        String ms = info.ping >= 0 ? info.ping + " мс" : info.ping == -2 ? "..." : "нет связи";
        Ui.text(context, cut((online.isEmpty() ? "" : online + " · ") + ms, room), tx, y + 20, Ui.fade(0xD0FFFFFF, p));
        String motd = info.label == null ? "" : info.label.getString().replaceAll("§.", "");
        String[] lines = motd.split("\\n");
        for (int i = 0; i < Math.min(2, lines.length); i++) {
            Ui.text(context, cut(lines[i].replaceAll("\\s+", " ").trim(), room), tx, y + 34 + i * 11, Ui.fade(0x90FFFFFF, p));
        }
        if (!hover) return;
        hit(x, y, w, CARD_H, () -> join(info));
        button(context, "Изм.", x + w - 58, y + 4, 32, false, () -> edit(info));
        button(context, deleting == info ? "!" : "X", x + w - 23, y + 4, 19, deleting == info, () -> {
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

    /** The average of the bright enough pixels, so a dark frame does not make every card gray. */
    private static int tintOf(NativeImage image) {
        long r = 0, g = 0, b = 0, n = 0;
        for (int x = 0; x < image.getWidth(); x += 4) {
            for (int y = 0; y < image.getHeight(); y += 4) {
                int c = image.getColorArgb(x, y);
                int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
                int weight = (c >>> 24) < 128 ? 0 : 1 + Math.max(cr, Math.max(cg, cb)) - Math.min(cr, Math.min(cg, cb));
                r += (long) cr * weight;
                g += (long) cg * weight;
                b += (long) cb * weight;
                n += weight;
            }
        }
        return n == 0 ? 0x6070A0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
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
            NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
            tints.put(info.address, tintOf(image));
            icon.load(image);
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
        field(context, "name", "Название", x, 62, 280);
        field(context, "address", "Адрес (Ctrl+V вставить)", x, 88, 280);
        button(context, "Сохранить", x, 118, 136, true, () -> {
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
        button(context, "Зайти без сохранения", x + 144, 118, 136, false, () -> {
            String address = value("address").trim();
            join(new ServerInfo(address, address, ServerInfo.ServerType.OTHER));
        });
        button(context, "Отмена", x, 144, 280, false, () -> form = false);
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
        leave(parent);
    }
}
