package dev.furaito;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;

/** Friends and shared configs. */
public class SocialScreen extends Page {
    /** The config as it was before the first one was taken from the cloud. */
    private static String backup;

    private final Screen parent;
    private boolean configs;
    private int age;
    private String confirm = "";

    public SocialScreen(Screen parent, boolean configs) {
        this(parent);
        this.configs = configs;
    }

    public SocialScreen(Screen parent) {
        this(parent, false);
    }

    public SocialScreen(Screen parent, boolean configs) {
        super("Друзья и конфиги");
        this.parent = parent;
        this.configs = configs;
    }

    @Override
    protected void init() {
        super.init();
        Cloud.message = "";
        Cloud.refreshFriends();
        Cloud.refreshConfigs();
    }

    @Override
    public void tick() {
        if (++age % 300 == 0 && !configs) Cloud.refreshFriends();
    }

    @Override
    public void close() {
        leave(parent);
    }

    @Override
    protected void draw(DrawContext context) {
        header(context, "Облако", parent);
        if (!Cloud.enabled()) {
            Ui.centered(context, "Облако выключено", W / 2, 60, Ui.text());
            Ui.centered(context, "Другие с клиентом увидят твой ник, статус и косметику.", W / 2, 80, Ui.dim());
            Ui.centered(context, "Сервер увидят только друзья, и только если разрешишь в профиле.", W / 2, 93, Ui.dim());
            button(context, "Включить", W / 2f - 60, 115, 120, true, () -> {
                Cloud.setEnabled(true);
                Cloud.refreshFriends();
                Cloud.refreshConfigs();
            });
            return;
        }
        button(context, "Друзья", 90, 7, 80, !configs, () -> show(false));
        button(context, "Конфиги", 174, 7, 80, configs, () -> show(true));
        if (configs) drawConfigs(context);
        else drawFriends(context);
        Ui.text(context, cut(Cloud.message, W - 20), 10, H - 13, Ui.dim());
    }

    private void show(boolean other) {
        configs = other;
        scroll = 0;
        confirm = "";
        if (configs) Cloud.refreshConfigs();
        else Cloud.refreshFriends();
    }

    /** A button that acts on the second click. */
    private void danger(DrawContext context, String id, float x, float y, Runnable action) {
        boolean armed = confirm.equals(id);
        button(context, armed ? "!" : "X", x, y, 18, armed, () -> {
            if (armed) action.run();
            confirm = armed ? "" : id;
        });
    }

    private boolean row(DrawContext context, float y) {
        if (y < 45 || y > H - 40) return false;
        Ui.round(context, 8, y, W - 16, 27, 8, Ui.card());
        return true;
    }

    private void drawFriends(DrawContext context) {
        field(context, "nick", "Ник друга", 8, 34, 200);
        button(context, "Добавить", 212, 34, 80, true, () -> {
            Cloud.addFriend(value("nick").trim());
            set("nick", "");
        });
        button(context, "Обновить", 296, 34, 96, false, Cloud::refreshFriends);
        float y = 60 - scroll;
        context.enableScissor(0, 58, W, H - 17);
        for (Cloud.Request request : Cloud.requests) {
            if (row(context, y)) {
                Ui.text(context, request.nick() + " хочет в друзья", 18, (int) y + 10, Ui.accent());
                button(context, "Принять", W - 94, y + 3, 60, true, () -> Cloud.accept(request));
                danger(context, "d" + request.uid(), W - 30, y + 3, () -> Cloud.decline(request));
            }
            y += 30;
        }
        for (Cloud.Friend friend : Cloud.friends) {
            if (row(context, y)) {
                Ui.round(context, 16, y + 11, 6, 6, 3, friend.online() ? Ui.accent() : Ui.off());
                Ui.text(context, friend.nick(), 28, (int) y + 10, Ui.text());
                String info = !friend.online() ? "не в сети" : !friend.server().isEmpty() ? friend.server()
                        : friend.status().isEmpty() ? "в сети" : friend.status();
                Ui.text(context, cut(info, 150), 140, (int) y + 10, Ui.dim());
                if (!friend.server().isEmpty() && client.world == null && ServerAddress.isValid(friend.server())) {
                    button(context, "Зайти", W - 86, y + 3, 52, true, () -> ConnectScreen.connect(this, client,
                            ServerAddress.parse(friend.server()),
                            new ServerInfo(friend.nick(), friend.server(), ServerInfo.ServerType.OTHER), false, null));
                }
                danger(context, "f" + friend.uid(), W - 30, y + 3, () -> Cloud.remove(friend));
            }
            y += 30;
        }
        context.disableScissor();
        maxScroll = Math.max(0, y + scroll - (H - 17));
        if (Cloud.friends.isEmpty() && Cloud.requests.isEmpty()) {
            Ui.centered(context, "Пока никого. У друга тоже должно быть включено облако.", W / 2, 110, Ui.dim());
        }
    }

    private void drawConfigs(DrawContext context) {
        field(context, "config", "Название твоего конфига", 8, 34, 200);
        button(context, "Выложить", 212, 34, 80, true, () -> {
            String name = value("config").trim();
            if (name.isEmpty()) {
                Cloud.message = "Сначала напиши название";
                return;
            }
            Cloud.publishConfig(name.substring(0, Math.min(24, name.length())));
            set("config", "");
        });
        if (backup != null) {
            button(context, "Вернуть мои", 296, 34, 96, false, () -> {
                Config.apply(backup);
                backup = null;
                Cloud.message = "Вернул как было";
            });
        } else {
            button(context, "Обновить", 296, 34, 96, false, Cloud::refreshConfigs);
        }
        float y = 60 - scroll;
        context.enableScissor(0, 58, W, H - 17);
        for (Cloud.Shared config : Cloud.configs) {
            if (row(context, y)) {
                Ui.text(context, cut(config.name(), 150), 18, (int) y + 10, Ui.text());
                Ui.text(context, "от " + config.author(), 180, (int) y + 10, Ui.dim());
                button(context, "Взять", W - 86, y + 3, 52, true, () -> {
                    if (backup == null) backup = Config.export();
                    Config.apply(config.data());
                    Cloud.message = "Применён " + config.name();
                });
                if (config.mine()) danger(context, "c" + config.id(), W - 30, y + 3, () -> Cloud.deleteConfig(config));
            }
            y += 30;
        }
        context.disableScissor();
        maxScroll = Math.max(0, y + scroll - (H - 17));
    }

    @Override
    public void close() {
        leave(() -> client.setScreen(parent));
    }
}
