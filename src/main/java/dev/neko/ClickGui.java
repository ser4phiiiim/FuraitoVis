package dev.neko;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

public class ClickGui extends Screen {
    private static final int W = 620;
    private static final int H = 340;
    /** Width of the column with the sections. */
    private static final int SIDE = 132;
    /** Where the scrolling part of the window starts and ends. */
    private static final int TOP = 38;
    private static final int BOTTOM = H - 8;
    private static final String[] COLOR_TITLES =
            {"Белый", "Мятный", "Оранжевый", "Синий", "Розовый", "Жёлтый", "Красный", "Фиолетовый"};

    private static Module.Tab tab = Module.Tab.VISUALS;
    private static Cosmetics.Category category = Cosmetics.Category.HAT;

    /** The characters are shown in the cosmetics tab instead of a category of items. */
    private static boolean dolls;

    /** The pages opened from the bottom of the side column, instead of a tab. */
    private static final int PROFILE = 1;
    private static final int LOOK = 2;
    private static final int ALL = 3;
    private boolean closing;
    /** What to do when the window has closed; null returns to the game. */
    private Runnable after;
    /** The change of view that waits for the old view to slide away. */
    private Runnable pending;
    private static final String[] TAB_ICONS = {"eye", "globe", "hud", "gear", "bolt", "hat"};

    /** A clickable place; the list is rebuilt on every frame together with the picture. */
    private record Hit(int x, int y, int w, int h, IntConsumer action) {}

    private final List<Hit> hits = new ArrayList<>();
    /** Current values of the running animations. */
    private final Map<String, Float> animations = new HashMap<>();
    private String search = "";
    private int page;
    /** Config key of the profile line that is being typed, or null. */
    private String typing;
    /** Cards opened by the right button while the compact look is on. */
    private final Set<Module> unfolded = EnumSet.noneOf(Module.class);
    /** Module waiting for a key to be bound, or null. */
    private Module binding;
    private boolean skipChar;
    private float scroll;
    private int maxScroll;
    private float opened;
    private float shown;
    private long lastFrame;
    private float step;
    private int mouseX;
    private int mouseY;
    private String hint = "";

    public ClickGui() {
        super(Text.literal("Neko Visuals"));
    }

    /** Opens straight on the profile or on the look settings. */
    public static ClickGui at(boolean profile) {
        ClickGui gui = new ClickGui();
        gui.page = profile ? PROFILE : LOOK;
        return gui;
    }

    private int left() { return (width - W) / 2; }

    private int top() { return (height - H - 20) / 2; }

    /** The window has the chosen size, but is shrunk when the screen is too small for it (large GUI scale). */
    private float fit() {
        float chosen = new float[]{1f, 0.85f, 1.15f}[Ui.option("size", 0, 3)];
        return Math.min(chosen, Math.min((width - 8f) / W, (height - 8f) / (H + 20)));
    }

    private double unscale(double value, int size) {
        return (value - size / 2.0) / fit() + size / 2.0;
    }

    private float animate(String key, float target, float start) {
        float value = animations.getOrDefault(key, start);
        value += (target - value) * Math.min(1f, step * 16);
        if (Math.abs(target - value) < 0.003f) value = target;
        animations.put(key, value);
        return value;
    }

    private static float ease(float t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private boolean over(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private void hit(int x, int y, int w, int h, IntConsumer action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    /** A clickable place inside the scrolling part: the hidden piece of it can't be clicked. */
    private void contentHit(int x, int y, int w, int h, IntConsumer action) {
        int from = Math.max(y, top() + TOP);
        int to = Math.min(y + h, top() + BOTTOM);
        if (to > from) hit(x, from, w, to - from, action);
    }

    private boolean hover(int x, int y, int w, int h) {
        return over(x, y, w, h) && mouseY >= top() + TOP && mouseY < top() + BOTTOM;
    }

    private void change(Runnable action) {
        if (Ui.option("animations", 0, 2) == 1) {
            action.run();
            switchView();
        } else pending = action;
    }

    /** Closes the window with its animation and only then opens another screen. */
    private void leaveTo(Runnable action) {
        if (Ui.option("animations", 0, 2) == 1) action.run();
        else {
            after = action;
            closing = true;
        }
    }

    private void switchView() {
        shown = 0;
        scroll = 0;
        binding = null;
        typing = null;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (Ui.option("blur", 0, 2) == 0) super.renderBackground(context, mouseX, mouseY, delta);
        else context.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(DrawContext context, int rawX, int rawY, float delta) {
        super.render(context, rawX, rawY, delta);
        long now = System.nanoTime();
        step = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        // Without animations every value jumps to its end at once.
        if (Ui.option("animations", 0, 2) == 1) step = 1;
        opened = closing ? Math.max(0f, opened - step / 0.18f) : Math.min(1f, opened + step / 0.22f);
        shown = pending != null ? Math.max(0f, shown - step / 0.1f) : Math.min(1f, shown + step / 0.38f);
        if (pending != null && shown == 0) {
            Runnable action = pending;
            pending = null;
            action.run();
            switchView();
        }
        mouseX = (int) unscale(rawX, width);
        mouseY = (int) unscale(rawY, height);
        hits.clear();

        int x = left();
        int y = top();
        context.getMatrices().pushMatrix();
        // The window grows a little while it opens.
        float scale = fit() * (closing ? Math.max(0.05f, ease(opened)) : 0.9f + 0.1f * ease(opened));
        context.getMatrices().translate(width / 2f, height / 2f + (1 - ease(opened)) * 14);
        context.getMatrices().scale(scale, scale);
        context.getMatrices().translate(-width / 2f, -height / 2f);

        // The sections and the content are two separate panels, as in CS menus.
        backdrop(context, x, y, SIDE - 6);
        backdrop(context, x + SIDE + 1, y, W - SIDE - 1);
        // Slowly falling stars, the same as on the site.
        if (!Ui.light()) for (int i = 0; i < 45; i++) {
            int px = x + 6 + (i * 97) % (W - 12);
            if (px >= x + SIDE - 8 && px < x + SIDE + 4) continue;
            int py = y + 6 + (int) ((i * 53 + System.currentTimeMillis() / (90 + i % 5 * 30)) % (H - 12));
            context.fill(px, py, px + 1, py + 1, i % 3 == 0 ? 0x70FFFFFF : 0x38FFFFFF);
        }
        header(context, x, y);
        footer(context, x, y);

        hint = "ЛКМ по названию включает, СКМ назначает клавишу";
        context.enableScissor(x + SIDE, y + TOP, x + W, y + BOTTOM);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int offset = Math.round(animate("scroll", scroll, 0));
        int slide = Math.round((1 - ease(shown)) * 24);
        int contentY = y + TOP + 2 - offset;
        int contentX = x + SIDE + slide;
        int height;
        if (page == PROFILE && search.isEmpty()) height = profile(context, contentX, contentY);
        else if (page == LOOK && search.isEmpty()) height = look(context, contentX, contentY);
        else if (page == 0 && tab == Module.Tab.COSMETICS && search.isEmpty()) height = cosmetics(context, contentX, contentY);
        else height = modules(context, contentX, contentY);
        context.disableScissor();
        maxScroll = Math.max(0, height + 4 - (BOTTOM - TOP));

        // A thin bar shows that there is more below.
        if (maxScroll > 0) {
            int track = BOTTOM - TOP;
            float part = track / (float) (track + maxScroll);
            Ui.round(context, x + W - 5, y + TOP + track * (1 - part) * (offset / (float) maxScroll), 2, track * part, 1, Ui.off());
        }
        int hintWidth = Ui.width(hint);
        Ui.round(context, x + (W - hintWidth) / 2f - 10, y + H + 5, hintWidth + 20, 15, 7, Ui.window());
        Ui.centered(context, hint, x + W / 2, y + H + 8, Ui.text());
        context.getMatrices().popMatrix();
        if (closing && opened <= 0.15f) {
            if (after != null) after.run();
            else super.close();
        }
    }

    private static void backdrop(DrawContext context, int x, int y, int w) {
        Ui.round(context, x - 3, y - 1, w + 6, H + 7, 15, 0x28000000);
        Ui.round(context, x - 1, y, w + 2, H + 2, 13, 0x30000000);
        Ui.round(context, x - 0.6f, y - 0.6f, w + 1.2f, H + 1.2f, 13, Ui.line());
        Ui.round(context, x, y, w, H, 12, Ui.window());
    }

    /** How far the piece number i of a new view has appeared: they come one after another. */
    private float appear(int i) {
        return ease(Math.max(0, Math.min(1, shown * 2.2f - Math.min(i, 12) * 0.1f)));
    }

    /** A soft haze over a piece that is still appearing. */
    private static void haze(DrawContext context, int x, int y, int w, int h, float p) {
        if (p >= 1) return;
        int color = (int) ((1 - p) * 230) << 24 | Ui.window() & 0xFFFFFF;
        Ui.round(context, x - 2, y - 2, w + 4, h + 4, 10, color);
    }

    @Override
    public void close() {
        if (Ui.option("animations", 0, 2) == 1) super.close();
        else closing = true;
    }

    /** One row of the side column. */
    private void row(DrawContext context, int x, int y, String title, String icon, boolean chosen, String count, IntConsumer action) {
        float glow = animate("side" + title, chosen ? 1 : over(x + 10, y, SIDE - 20, 18) ? 0.5f : 0, chosen ? 1 : 0);
        if (glow > 0) Ui.round(context, x + 10, y, SIDE - 20, 18, 6, Ui.mix(Ui.window(), Ui.cardHover(), glow));
        Ui.icon(context, icon, x + 15, y + 4, 10, Ui.text());
        Ui.text(context, title, x + 30, y + 5, Ui.text());
        if (!count.isEmpty()) Ui.text(context, count, x + SIDE - 15 - Ui.width(count), y + 5, Ui.dim());
        if (chosen) Ui.round(context, x + SIDE - 9, y + 3, 3, 12, 1, Ui.accent());
        hit(x + 10, y, SIDE - 20, 18, action);
    }

    private void header(DrawContext context, int x, int y) {
        Ui.icon(context, "cat", x + 15, y + 13, 14, Ui.accent());
        Ui.title(context, "Neko", x + 34, y + 16, Ui.text());

        Ui.text(context, "Разделы", x + 14, y + 30, Ui.dim());
        int total = 0;
        for (Module m : Module.values()) if (m.enabled) total++;
        row(context, x, y + 40, "Все", "grid", page == ALL, total > 0 ? "" + total : "", button -> open(ALL));
        for (Module.Tab t : Module.Tab.values()) {
            int on = 0;
            for (Module m : Module.values()) if (m.tab == t && m.enabled) on++;
            row(context, x, y + 58 + t.ordinal() * 19, t.title, TAB_ICONS[t.ordinal()], t == tab && page == 0,
                    on > 0 ? "" + on : "", button -> {
                open(0, t);
            });
        }
        Ui.text(context, "Настройки", x + 14, y + 176, Ui.dim());
        row(context, x, y + 187, "Конфиги", "cloud", false, "",
                button -> leaveTo(() -> client.setScreen(new SocialScreen(new ClickGui(), true))));
        row(context, x, y + 206, "Друзья", "users", false, "",
                button -> leaveTo(() -> client.setScreen(new SocialScreen(new ClickGui(), false))));
        row(context, x, y + 225, "Вид меню", "sliders", page == LOOK, "", button -> open(LOOK));
        row(context, x, y + 244, "Редактор HUD", "hud", false, "", button -> leaveTo(() -> client.setScreen(new HudEditor())));
        row(context, x, y + 263, "Поиск", "search", !search.isEmpty(), "", button -> open(ALL));

        String title = !search.isEmpty() ? "Поиск" : page == PROFILE ? "Профиль" : page == LOOK ? "Вид меню" : page == ALL ? "Все" : tab.title;
        String icon = !search.isEmpty() ? "search" : page == PROFILE ? "cat" : page == LOOK ? "sliders"
                : page == ALL ? "grid" : TAB_ICONS[tab.ordinal()];
        Ui.panel(context, x + SIDE + 8, y + 10, 21, 21, 7, Ui.window());
        Ui.icon(context, icon, x + SIDE + 13, y + 15, 11, Ui.text());
        Ui.title(context, title, x + SIDE + 36, y + 16, Ui.text());
        int sx = x + W - 118;
        Ui.panel(context, sx, y + 10, 108, 21, 7, Ui.card());
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        if (search.isEmpty()) Ui.text(context, "Начни печатать...", sx + 9, y + 16, Ui.dim());
        else {
            String tail = search;
            while (Ui.width(tail) > 86) tail = tail.substring(1);
            Ui.text(context, tail + (caret ? "_" : ""), sx + 9, y + 16, Ui.text());
        }

        if (tab == Module.Tab.HUD && page == 0 && search.isEmpty()) {
            String move = "Переместить HUD";
            int w = Ui.width(move) + 18;
            int mx = sx - w - 6;
            Ui.round(context, mx, y + 10, w, 21, 7, over(mx, y + 10, w, 21) ? Ui.mix(Ui.accent(), Ui.text(), 0.2f) : Ui.accent());
            Ui.text(context, move, mx + 9, y + 16, Ui.onAccent());
            if (over(mx, y + 10, w, 21)) hint = "Перетаскивай элементы HUD мышкой";
            hit(mx, y + 10, w, 21, button -> leaveTo(() -> client.setScreen(new HudEditor())));
        }
    }

    private String profileName() {
        String name = Config.extra.getProperty("opt.name", "");
        return name.isEmpty() ? client.getSession().getUsername() : name;
    }

    private String profileStatus() {
        return Config.extra.getProperty("opt.status", "");
    }

    /** Skin head, first letter or the paper plane, as chosen in the profile. */
    private void avatar(DrawContext context, int x, int y, int size) {
        int kind = Ui.option("avatar", 0, 3);
        if (kind == 0 && client.player != null) {
            PlayerSkinDrawer.draw(context, client.player.getSkin(), x, y, size);
            return;
        }
        Ui.round(context, x, y, size, size, size / 4f, Ui.accent());
        if (kind == 2) {
            Ui.icon(context, "cat", x + size / 6, y + size / 6, size - size / 3, Ui.onAccent());
        } else {
            String letter = profileName().substring(0, 1).toUpperCase(Locale.ROOT);
            Ui.centered(context, letter, x + size / 2, y + size / 2 - 4, Ui.onAccent());
        }
    }

    /** The profile card and the button of the look settings at the bottom of the side column. */
    private void footer(DrawContext context, int x, int y) {
        int py = y + H - 41;
        boolean card = over(x + 10, py, SIDE - 20, 31);
        Ui.panel(context, x + 10, py, SIDE - 20, 31, 8, page == PROFILE || card ? Ui.cardHover() : Ui.window());
        avatar(context, x + 14, py + 6, 19);
        String status = profileStatus().isEmpty() ? "Neko Visuals" : profileStatus();
        Ui.text(context, fitText(profileName(), SIDE - 52), x + 37, py + 6, Ui.text());
        Ui.text(context, fitText(status, SIDE - 52), x + 37, py + 18, Ui.dim());
        if (card) hint = "Твой профиль";
        hit(x + 10, py, SIDE - 20, 31, button -> open(PROFILE));
    }

    private void open(int chosen) {
        open(chosen, tab);
    }

    private void open(int chosen, Module.Tab next) {
        change(() -> {
            tab = next;
            page = chosen;
            search = "";
        });
    }

    /** One line of a settings page: a name on the left and a value on the right. */
    private void option(DrawContext context, int x, int y, String title, String value, IntConsumer action) {
        int w = W - SIDE - 18;
        float glow = animate("opt" + title, hover(x + 8, y, w, 23) ? 1 : 0, 0);
        Ui.panel(context, x + 8, y, w, 23, 7, Ui.mix(Ui.card(), Ui.cardHover(), glow));
        Ui.text(context, title, x + 18, y + 7, Ui.dim());
        Ui.text(context, value, x + w - 2 - Ui.width(value), y + 7, Ui.text());
        contentHit(x + 8, y, w, 23, action);
    }

    private void cycle(DrawContext context, int x, int y, String title, String key, String... values) {
        int now = Ui.option(key, 0, values.length);
        option(context, x, y, title, values[now],
                button -> Ui.setOption(key, Math.floorMod(now + (button == 1 ? -1 : 1), values.length)));
    }

    private int profile(DrawContext context, int x, int y) {
        hint = typing != null ? "Печатай, Enter чтобы закончить"
                : Cloud.enabled() ? "Статус и косметику видят другие с клиентом" : "Облако выключено: профиль видишь только ты";
        int w = W - SIDE - 18;
        Ui.round(context, x + 8, y, w, 62, 9, Ui.card());
        Ui.round(context, x + 8, y, w, 22, 9, Ui.mix(Ui.card(), Ui.accent(), 0.35f));
        avatar(context, x + 20, y + 12, 38);
        Ui.text(context, profileName(), x + 68, y + 29, Ui.text());
        String status = profileStatus();
        Ui.text(context, status.isEmpty() ? "Статуса нет" : status, x + 68, y + 43, Ui.dim());

        String caret = System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "";
        String name = Config.extra.getProperty("opt.name", "");
        option(context, x, y + 68, "Имя в клиенте", "opt.name".equals(typing) ? name + caret
                : name.isEmpty() ? "как в игре" : name, button -> type("opt.name", button));
        option(context, x, y + 94, "Статус", "opt.status".equals(typing) ? status + caret
                : status.isEmpty() ? "нажми, чтобы написать" : status, button -> type("opt.status", button));
        cycle(context, x, y + 120, "Аватар", "avatar", "Голова скина", "Буква", "Самолётик");
        option(context, x, y + 146, "Облако (друзья, косметика, конфиги)", Cloud.enabled() ? "Включено" : "Выключено",
                button -> Cloud.setEnabled(!Cloud.enabled()));
        cycle(context, x, y + 172, "Друзья видят мой сервер", "shareServer", "Нет", "Да");
        option(context, x, y + 198, "Друзья и конфиги", "открыть", button -> client.setScreen(new SocialScreen(this)));
        option(context, x, y + 224, "Код для кабинета на сайте (клик: копировать)",
                !Cloud.enabled() ? "включи облако" : Account.code() + (Account.linked ? "  привязан" : ""),
                button -> client.keyboard.setClipboard(Account.code()));
        Ui.text(context, "ПКМ по имени или статусу очищает строку", x + 18, y + 253, Ui.dim());
        return 268;
    }

    private void type(String key, int button) {
        if (button == 1) Config.extra.remove(key);
        typing = button == 1 ? null : key;
    }

    private int look(DrawContext context, int x, int y) {
        hint = "ЛКМ следующий вариант, ПКМ предыдущий";
        int w = W - SIDE - 18;
        int theme = Ui.theme();
        option(context, x, y, "Тема", Ui.THEMES[theme],
                button -> Ui.setOption("theme", Math.floorMod(theme + (button == 1 ? -1 : 1), Ui.THEMES.length)));

        Ui.round(context, x + 8, y + 26, w, 23, 7, Ui.card());
        Ui.text(context, "Цвет клиента", x + 18, y + 33, Ui.dim());
        for (int i = 0; i < Config.COLORS.length; i++) {
            int index = i;
            int cx = x + w - 180 + i * 20;
            int cy = y + 31;
            float chosen = animate("color" + i, Config.color == i ? 1 : 0, Config.color == i ? 1 : 0);
            if (chosen > 0) Ui.round(context, cx - 2 * chosen, cy - 2 * chosen, 13 + 4 * chosen, 13 + 4 * chosen, 9, Ui.text());
            Ui.round(context, cx - 0.5f, cy - 0.5f, 14, 14, 7, Ui.off());
            Ui.round(context, cx, cy, 13, 13, 7, 0xFF000000 | Config.COLORS[i]);
            if (hover(cx - 3, cy - 3, 19, 19)) hint = COLOR_TITLES[i] + " цвет клиента";
            contentHit(cx - 3, cy - 3, 19, 19, button -> Config.color = index);
        }

        String hex = Config.extra.getProperty("opt.hex", "");
        float own = animate("own", Config.color == Config.OWN ? 1 : 0, Config.color == Config.OWN ? 1 : 0);
        if (own > 0) Ui.round(context, x + w - 20 - 2 * own, y + 31 - 2 * own, 13 + 4 * own, 13 + 4 * own, 9, Ui.text());
        Ui.round(context, x + w - 20, y + 31, 13, 13, 7, 0xFF000000 | (Config.color == Config.OWN ? Config.rgb() : 0x808080));
        contentHit(x + w - 23, y + 28, 19, 19, button -> Config.color = Config.OWN);
        option(context, x, y + 234, "Свой цвет (HEX)", "opt.hex".equals(typing) ? "#" + hex + "_" : hex.isEmpty() ? "например FF7FB0" : "#" + hex,
                button -> {
                    type("opt.hex", button);
                    Config.color = Config.OWN;
                });

        option(context, x, y + 260, "Фон главного меню", Backgrounds.selected().title,
                button -> client.setScreen(new BackgroundScreen(this)));

        cycle(context, x, y + 52, "Прозрачность окна", "alpha", "Почти нет", "Средняя", "Сильная");
        cycle(context, x, y + 78, "Углы", "corners", "Скруглённые", "Острые", "Круглые");
        cycle(context, x, y + 104, "Размер меню", "size", "Обычный", "Маленький", "Большой");
        cycle(context, x, y + 130, "Карточки модулей", "compact", "С описанием", "Компактные");
        cycle(context, x, y + 156, "Размытие за меню", "blur", "Да", "Нет");
        cycle(context, x, y + 182, "Анимации", "animations", "Да", "Нет");
        cycle(context, x, y + 208, "Своё главное меню", "mainmenu", "Да", "Нет");
        return 286;
    }

    private List<Module> visible() {
        String query = search.trim().toLowerCase(Locale.ROOT);
        List<Module> list = new ArrayList<>();
        for (Module m : Module.values()) {
            boolean match = query.isEmpty() ? page == ALL || m.tab == tab : m.title.toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(m);
        }
        return list;
    }

    /** Cuts the text so that it fits into the given width. */
    private static String fitText(String value, int width) {
        if (Ui.width(value) <= width) return value;
        while (value.length() > 1 && Ui.width(value + "...") > width) value = value.substring(0, value.length() - 1);
        return value + "...";
    }

    /** The height of a card: a title, what it does and one line for every setting. */
    private static int cardHeight(Module m, boolean full) {
        return full ? 38 + m.settings.length * 17 + (m.settings.length > 0 ? 3 : 0) : 24;
    }

    private int modules(DrawContext context, int x, int y) {
        List<Module> list = visible();
        int wide = (W - SIDE - 24) / 3;
        boolean compact = Ui.option("compact", 0, 2) == 1;
        if (list.isEmpty()) Ui.centered(context, "Ничего не найдено", x + (W - SIDE) / 2, y + 20, Ui.dim());
        int[] columns = new int[3];
        int number = 0;
        for (Module m : list) {
            boolean full = !compact || unfolded.contains(m);
            int h = cardHeight(m, full);
            // Each card goes to the shortest column.
            int column = columns[1] < columns[0] ? 1 : 0;
            if (columns[2] < columns[column]) column = 2;
            int mx = x + 6 + column * (wide + 6);
            int my = y + columns[column];
            columns[column] += h + 6;
            if (my + h < top() + TOP || my > top() + BOTTOM) continue;
            float p = appear(number++);
            my += Math.round((1 - p) * 16);
            card(context, m, mx, my, wide, h, full, compact);
            haze(context, mx, my, wide, h, p);
        }
        return Math.max(columns[0], Math.max(columns[1], columns[2]));
    }

    private void card(DrawContext context, Module m, int x, int y, int w, int h, boolean full, boolean compact) {
        float glow = animate("over" + m, hover(x, y, w, h) ? 1 : 0, 0);
        float on = animate("on" + m, m.enabled ? 1 : 0, m.enabled ? 1 : 0);
        Ui.panel(context, x, y, w, h, 9, Ui.mix(Ui.card(), Ui.cardHover(), glow * 0.35f));

        boolean locked = m.tab == Module.Tab.PLUS && !Cloud.plus;
        if (full) context.fill(x + 1, y + 21, x + w - 1, y + 22, Ui.line());
        if (locked && hover(x, y, w, h)) hint = "Нужен Neko Plus: оформляется в кабинете на сайте";
        contentHit(x, y, w, full ? 34 : h, button -> {
            if (locked) return;
            if (button == 0) {
                m.enabled = !m.enabled;
                Extras.toggled(m.enabled);
            } else if (button == 2) binding = m;
            else if (compact && !unfolded.remove(m)) unfolded.add(m);
        });
        String key = binding == m ? "..." : m.key >= 0 ? fitText(Hud.keyName(m.key), 34) : "-";
        int chip = Math.max(16, Ui.width(key) + 8);
        int chipX = x + w - 34 - chip;
        Ui.text(context, fitText(m.title, chipX - x - 12), x + 8, y + 8, Ui.mix(Ui.dim(), Ui.text(), Math.max(on, glow)));
        Ui.round(context, chipX, y + 5, chip, 14, 5, Ui.off());
        Ui.text(context, key, chipX + (chip - Ui.width(key)) / 2, y + 8, Ui.dim());
        contentHit(chipX, y + 5, chip, 14, button -> {
            if (button == 1) m.key = -1;
            else binding = m;
        });
        if (locked) {
            Ui.round(context, x + w - 30, y + 6, 26, 14, 7, Ui.accent());
            Ui.text(context, "Plus", x + w - 17 - Ui.width("Plus") / 2, y + 9, Ui.onAccent());
        } else toggle(context, x + w - 30, y + 6, on);
        if (!full) return;
        Ui.text(context, fitText(Info.of(m), w - 16), x + 8, y + 25, Ui.dim());

        for (int i = 0; i < m.settings.length; i++) {
            Setting s = m.settings[i];
            int ry = y + 38 + i * 17;
            float over = animate("row" + m + i, hover(x + 4, ry, w - 8, 15) ? 1 : 0, 0);
            String value = s.value();
            int box = Math.max(44, Ui.width(value) + 18);
            Ui.text(context, fitText(s.title, w - box - 18), x + 8, ry + 3, Ui.mix(Ui.dim(), Ui.text(), over));
            Ui.panel(context, x + w - 6 - box, ry, box, 15, 5, Ui.mix(Ui.window(), Ui.cardHover(), over));
            Ui.text(context, value, x + w - 16 - Ui.width(value), ry + 3, Ui.text());
            // Two small marks show that the value can be stepped.
            context.fill(x + w - 12, ry + 5, x + w - 10, ry + 6, Ui.dim());
            context.fill(x + w - 12, ry + 9, x + w - 10, ry + 10, Ui.dim());
            contentHit(x + 4, ry, w - 8, 16, button -> s.step(button == 1 ? -1 : 1));
        }
    }

    private void toggle(DrawContext context, int x, int y, float on) {
        Ui.round(context, x, y, 28, 15, 8, Ui.mix(Ui.off(), Ui.accent(), on));
        int knob = Ui.mix(Ui.light() ? 0xFFFFFFFF : 0xFF8494AA, Ui.onAccent(), on);
        Ui.round(context, x + 2.5f + 13 * ease(on), y + 2.5f, 10, 10, 5, knob);
    }

    private int characters(DrawContext context, int x, int y) {
        hint = "Твой аниме-персонаж. Видно в F5 и другим с клиентом";
        Setting who = Module.ANIME_MODEL.settings[0];
        for (int i = 0; i <= who.values.length; i++) {
            int item = i;
            int cx = x + 8 + (i % 5) * 93;
            int cy = y + 25 + (i / 5) * 98;
            if (cy + 94 < top() + TOP || cy > top() + BOTTOM) continue;
            boolean locked = i > AnimeModel.FIRST_PLUS && !Cloud.plus;
            boolean chosen = i == 0 ? !Module.ANIME_MODEL.enabled : Module.ANIME_MODEL.enabled && who.index == i - 1;
            float glow = animate("doll" + i, hover(cx, cy, 89, 94) ? 1 : 0, 0);
            float p = appear(i);
            cy += Math.round((1 - p) * 14);
            if (chosen) Ui.round(context, cx - 1.5f, cy - 1.5f, 92, 97, 9, Ui.accent());
            Ui.round(context, cx, cy, 89, 94, 8, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            if (i == 0) Ui.centered(context, "Выключить", cx + 44, cy + 43, Ui.dim());
            else {
                context.enableScissor(cx, cy, cx + 89, cy + 81);
                Preview.doll(context, i - 1, cx + 44, cy + 42 - 2 * glow);
                context.disableScissor();
                String name = who.values[i - 1].replace(" (Plus)", "");
                Ui.centered(context, name, cx + 44, cy + 83, chosen ? Ui.text() : Ui.dim());
                if (locked) {
                    Ui.round(context, cx + 57, cy + 3, 29, 12, 6, Ui.accent());
                    Ui.text(context, "Plus", cx + 61, cy + 5, Ui.onAccent());
                }
            }
            haze(context, cx, cy, 89, 94, p);
            contentHit(cx, cy, 89, 94, button -> {
                if (locked) return;
                Module.ANIME_MODEL.enabled = item > 0;
                if (item > 0) who.index = item - 1;
                Extras.toggled(item > 0);
            });
        }
        return 25 + (who.values.length / 5 + 1) * 98;
    }

    private int cosmetics(DrawContext context, int x, int y) {
        hint = "Выбери вещь, повторный клик снимает. Видно в F5";
        boolean swords = Gear.is(category);
        if (swords) hint = "Выбери сверху материал, ниже его новый вид. Видно только тебе";
        int tx = x + 8;
        {
            int w = Ui.width("Персонаж") + 12;
            Ui.round(context, tx, y, w, 19, 9, dolls ? Ui.accent() : hover(tx, y, w, 19) ? Ui.cardHover() : Ui.card());
            Ui.text(context, "Персонаж", tx + 6, y + 5, dolls ? Ui.onAccent() : Ui.dim());
            contentHit(tx, y, w, 19, button -> change(() -> dolls = true));
            tx += w + 3;
        }
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = Ui.width(c.title) + 12;
            if (c == category && !dolls) Ui.round(context, tx, y, w, 19, 9, Ui.accent());
            else Ui.round(context, tx, y, w, 19, 9, hover(tx, y, w, 19) ? Ui.cardHover() : Ui.card());
            Ui.text(context, c.title, tx + 6, y + 5, c == category && !dolls ? Ui.onAccent() : Ui.dim());
            contentHit(tx, y, w, 19, button -> {
                change(() -> {
                    category = c;
                    dolls = false;
                });
            });
            tx += w + 3;
        }

        if (dolls) return characters(context, x, y);

        int grid = y + 25;
        if (swords) {
            String[] names = Gear.materials(category);
            Gear.material = Math.min(Gear.material, names.length - 1);
            int mx = x + 8;
            for (int i = 0; i < names.length; i++) {
                int material = i;
                int w = Ui.width(names[i]) + 10;
                boolean on = Gear.material == i;
                Ui.round(context, mx, grid, w, 17, 8, on ? Ui.accent() : hover(mx, grid, w, 17) ? Ui.cardHover() : Ui.card());
                Ui.text(context, names[i], mx + 5, grid + 4, on ? Ui.onAccent() : Ui.dim());
                contentHit(mx, grid, w, 17, button -> Gear.material = material);
                mx += w + 3;
            }
            grid += 22;
        }
        for (int i = 0; i <= category.items.length; i++) {
            int item = i;
            int cx = x + 8 + (i % 5) * 93;
            int cy = grid + (i / 5) * 58;
            if (cy + 54 < top() + TOP || cy > top() + BOTTOM) continue;
            boolean chosen = (swords ? Gear.chosen(category) : category.selected()) == i;
            boolean over = hover(cx, cy, 89, 54);
            float glow = animate("tile" + category + i, over ? 1 : 0, 0);
            float picked = animate("pick" + category + i, chosen ? 1 : 0, chosen ? 1 : 0);
            float p = appear(i);
            int rise = Math.round((1 - p) * 14);
            cy += rise;
            if (over) hint = i > 0 ? Info.of(category, i - 1)
                    : swords && Gear.material > 0 ? "Как выбрано во «Все»" : "Снять вещь из этой категории";

            if (picked > 0) {
                Ui.round(context, cx - 1.5f, cy - 1.5f, 92, 57, 9, Ui.mix(Ui.accent() & 0xFFFFFF, Ui.accent(), picked));
            }
            Ui.round(context, cx, cy, 89, 54, 8, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            if (i == 0) {
                Ui.centered(context, swords && Gear.material > 0 ? "Как у всех" : "Ничего", cx + 44, cy + 23, Ui.dim());
            } else {
                if (swords) {
                    context.getMatrices().pushMatrix();
                    context.getMatrices().translate(cx + 44, cy + 22 - 2 * glow);
                    context.getMatrices().scale(2, 2);
                    context.drawItem(Gear.preview(category, i), -8, -8);
                    context.getMatrices().popMatrix();
                } else {
                    context.enableScissor(cx, cy, cx + 89, cy + 41);
                    Preview.draw(context, category, i - 1, Cosmetics.color(category.colorOption()), cx + 44, cy + 23, 36);
                    context.disableScissor();
                }
                Ui.centered(context, category.items[i - 1], cx + 44, cy + 43, chosen ? Ui.text() : Ui.dim());
                String lock = Plus.lock(category, i);
                if (lock != null) {
                    int w = Ui.width(lock) + 8;
                    Ui.round(context, cx + 85 - w, cy + 3, w, 12, 6, Ui.accent());
                    Ui.text(context, lock, cx + 89 - w, cy + 5, Ui.onAccent());
                    if (over) hint = lock + ": оформляется в личном кабинете на сайте";
                }
            }
            haze(context, cx, cy, 89, 54, p);
            contentHit(cx, cy, 89, 54, button -> {
                if (item > 0 && Plus.lock(category, item) != null) return;
                int next = (swords ? Gear.chosen(category) : category.selected()) == item ? 0 : item;
                if (swords) Gear.choose(category, next);
                else category.select(next);
                Extras.toggled(next > 0);
            });
        }
        int bottom = grid - y + (category.items.length / 5 + 1) * 58;

        if (!swords) {
            int hy = y + bottom + 2;
            Ui.text(context, "Высота: " + Cosmetics.height(category), x + 12, hy + 5, Ui.text());
            for (int i = 0; i < 2; i++) {
                int direction = i == 0 ? -1 : 1;
                int bx = x + 128 + i * 24;
                Ui.round(context, bx, hy, 20, 19, 7, hover(bx, hy, 20, 19) ? Ui.cardHover() : Ui.card());
                Ui.centered(context, i == 0 ? "-" : "+", bx + 10, hy + 5, Ui.text());
                contentHit(bx, hy, 20, 19, button -> Cosmetics.move(category, direction));
            }
        {
                String color = Cosmetics.COLOR_NAMES[category.colorOption()];
                int colorWidth = Ui.width(color) + 26;
                int colorX = x + W - SIDE - 10 - colorWidth;
                Ui.round(context, colorX, hy, colorWidth, 19, 9, hover(colorX, hy, colorWidth, 19) ? Ui.cardHover() : Ui.card());
                Ui.round(context, colorX + 7, hy + 5, 9, 9, 5, 0xFF000000 | Cosmetics.color(category.colorOption()));
                Ui.text(context, color, colorX + 20, hy + 5, Ui.text());
                contentHit(colorX, hy, colorWidth, 19, button -> category.nextColor());
            }
    
            bottom += 23;
        }
        return bottom;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        double x = unscale(click.x(), width);
        double y = unscale(click.y(), height);
        // A click ends typing; a click on the same line starts it again.
        typing = null;
        // The last drawn place is on top.
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (x >= hit.x && x < hit.x + hit.w && y >= hit.y && y < hit.y + hit.h) {
                hit.action.accept(click.button());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) vertical * 24));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int code = input.key();
        if (closing) return true;
        if (typing != null) {
            if (code == GLFW.GLFW_KEY_ENTER || code == GLFW.GLFW_KEY_ESCAPE) typing = null;
            else if (code == GLFW.GLFW_KEY_BACKSPACE) {
                String value = Config.extra.getProperty(typing, "");
                if (!value.isEmpty()) Config.extra.setProperty(typing, value.substring(0, value.length() - 1));
            }
            return true;
        }
        if (binding != null) {
            // Esc and Delete remove the bind.
            binding.key = code == GLFW.GLFW_KEY_ESCAPE || code == GLFW.GLFW_KEY_DELETE ? -1 : code;
            binding = null;
            // The same key press also arrives as a typed letter, which is not meant for the search.
            skipChar = true;
            return true;
        }
        skipChar = false;
        if (code == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        if (code == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            switchView();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (skipChar || !input.isValidChar()) return true;
        if (typing != null) {
            String value = Config.extra.getProperty(typing, "");
            boolean hex = typing.equals("opt.hex");
            if (hex && !input.asString().matches("[0-9A-Fa-f]")) return true;
            if (value.length() < (hex ? 6 : typing.equals("opt.name") ? 16 : 32)) {
                Config.extra.setProperty(typing, value + (hex ? input.asString().toUpperCase(Locale.ROOT) : input.asString()));
            }
            return true;
        }
        if (search.length() >= 30) return true;
        search += input.asString();
        switchView();
        return true;
    }

    @Override
    public void removed() {
        Config.save();
        Extras.menu(false);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
