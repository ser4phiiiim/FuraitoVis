package dev.furaito;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

public class ClickGui extends Screen {
    private static final int W = 460;
    private static final int H = 264;
    /** Where the scrolling part of the window starts and ends. */
    private static final int TOP = 42;
    private static final int BOTTOM = H - 32;
    private static final String[] COLOR_TITLES =
            {"Мятный", "Оранжевый", "Синий", "Розовый", "Жёлтый", "Красный", "Фиолетовый", "Белый"};

    private static Module.Tab tab = Module.Tab.VISUALS;
    private static Cosmetics.Category category = Cosmetics.Category.HAT;

    /** A clickable place; the list is rebuilt on every frame together with the picture. */
    private record Hit(int x, int y, int w, int h, IntConsumer action) {}

    private final List<Hit> hits = new ArrayList<>();
    /** Current values of the running animations. */
    private final Map<String, Float> animations = new HashMap<>();
    private String search = "";
    /** Module whose settings are open, or null for the module list. */
    private Module editing;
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
        super(Text.literal("Furaito Visuals"));
    }

    private int left() { return (width - W) / 2; }

    private int top() { return (height - H - 20) / 2; }

    /** The window is shrunk when the screen is too small for it (large GUI scale). */
    private float fit() {
        return Math.min(1f, Math.min((width - 8f) / W, (height - 8f) / (H + 20)));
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

    private void switchView() {
        shown = 0;
        scroll = 0;
        binding = null;
    }

    @Override
    public void render(DrawContext context, int rawX, int rawY, float delta) {
        super.render(context, rawX, rawY, delta);
        long now = System.nanoTime();
        step = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        opened = Math.min(1f, opened + step / 0.22f);
        shown = Math.min(1f, shown + step / 0.2f);
        mouseX = (int) unscale(rawX, width);
        mouseY = (int) unscale(rawY, height);
        hits.clear();

        int x = left();
        int y = top();
        context.getMatrices().pushMatrix();
        // The window grows a little while it opens.
        float scale = fit() * (0.9f + 0.1f * ease(opened));
        context.getMatrices().translate(width / 2f, height / 2f + (1 - ease(opened)) * 14);
        context.getMatrices().scale(scale, scale);
        context.getMatrices().translate(-width / 2f, -height / 2f);

        Ui.round(context, x - 3, y - 1, W + 6, H + 7, 15, 0x28000000);
        Ui.round(context, x - 1, y, W + 2, H + 2, 13, 0x30000000);
        Ui.round(context, x, y, W, H, 12, Ui.window());
        header(context, x, y);

        hint = "ЛКМ включить, ПКМ настройки, СКМ бинд";
        context.enableScissor(x, y + TOP, x + W, y + BOTTOM);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int offset = Math.round(animate("scroll", scroll, 0));
        int slide = Math.round((1 - ease(shown)) * 24);
        int contentY = y + TOP + 2 - offset;
        int height;
        if (tab == Module.Tab.COSMETICS && search.isEmpty()) height = cosmetics(context, x + slide, contentY);
        else if (editing != null) height = settings(context, x + slide, contentY);
        else height = modules(context, x + slide, contentY);
        context.disableScissor();
        maxScroll = Math.max(0, height + 4 - (BOTTOM - TOP));

        footer(context, x, y);
        int hintWidth = Ui.width(hint);
        Ui.round(context, x + (W - hintWidth) / 2f - 10, y + H + 5, hintWidth + 20, 15, 7, Ui.window());
        Ui.centered(context, hint, x + W / 2, y + H + 8, Ui.text());
        context.getMatrices().popMatrix();
    }

    private void header(DrawContext context, int x, int y) {
        // Paper plane made of two thin triangles.
        for (int i = 0; i < 12; i++) context.fill(x + 12 + i, y + 16 + i / 3, x + 13 + i, y + 23 - i / 2, Ui.accent());
        Ui.text(context, "Furaito", x + 29, y + 15, Ui.text());

        int tx = x + 78;
        int selectedX = tx;
        int selectedWidth = 0;
        for (Module.Tab t : Module.Tab.values()) {
            int w = Ui.width(t.title) + 14;
            if (t == tab) {
                selectedX = tx;
                selectedWidth = w;
            }
            tx += w + 2;
        }
        float pill = animate("tabX", selectedX - x, selectedX - x);
        float pillWidth = animate("tabW", selectedWidth, selectedWidth);
        Ui.round(context, x + pill, y + 10, pillWidth, 20, 7, Ui.card());
        Ui.round(context, x + pill + 7, y + 28, pillWidth - 14, 2, 1, Ui.accent());

        tx = x + 78;
        for (Module.Tab t : Module.Tab.values()) {
            int w = Ui.width(t.title) + 14;
            Ui.text(context, t.title, tx + 7, y + 15, t == tab || over(tx, y + 10, w, 20) ? Ui.text() : Ui.dim());
            hit(tx, y + 10, w, 20, button -> {
                tab = t;
                editing = null;
                search = "";
                switchView();
            });
            tx += w + 2;
        }

        int sx = x + W - 100;
        Ui.round(context, sx, y + 10, 90, 20, 7, Ui.card());
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        if (search.isEmpty()) Ui.text(context, "Поиск...", sx + 8, y + 15, Ui.dim());
        else {
            String tail = search;
            while (Ui.width(tail) > 70) tail = tail.substring(1);
            Ui.text(context, tail + (caret ? "_" : ""), sx + 8, y + 15, Ui.text());
        }
    }

    private void footer(DrawContext context, int x, int y) {
        int fy = y + H - 22;
        Ui.text(context, "Цвет", x + 12, fy + 2, Ui.dim());
        for (int i = 0; i < Config.COLORS.length; i++) {
            int index = i;
            int cx = x + 40 + i * 19;
            float chosen = animate("color" + i, Config.color == i ? 1 : 0, Config.color == i ? 1 : 0);
            if (chosen > 0) Ui.round(context, cx - 2 * chosen, fy - 2 * chosen + 1, 12 + 4 * chosen, 12 + 4 * chosen, 9, Ui.text());
            Ui.round(context, cx - 0.5f, fy + 0.5f, 13, 13, 7, Ui.off());
            Ui.round(context, cx, fy + 1, 12, 12, 6, 0xFF000000 | Config.COLORS[i]);
            if (over(cx - 2, fy - 2, 16, 18)) hint = COLOR_TITLES[i] + " цвет клиента";
            hit(cx - 2, fy - 2, 16, 18, button -> Config.color = index);
        }

        if (tab == Module.Tab.HUD) {
            String move = "Переместить HUD";
            int mw = Ui.width(move) + 20;
            int mx = x + 200;
            Ui.round(context, mx, fy - 3, mw, 19, 7, over(mx, fy - 3, mw, 19) ? Ui.mix(Ui.accent(), Ui.text(), 0.2f) : Ui.accent());
            Ui.text(context, move, mx + 10, fy + 2, Ui.onAccent());
            if (over(mx, fy - 3, mw, 19)) hint = "Перетаскивай элементы HUD мышкой";
            hit(mx, fy - 3, mw, 19, button -> client.setScreen(new HudEditor()));
        }

        String theme = Ui.light() ? "Светлая тема" : "Тёмная тема";
        int w = Ui.width(theme) + 30;
        int bx = x + W - 10 - w;
        Ui.round(context, bx, fy - 3, w, 19, 7, over(bx, fy - 3, w, 19) ? Ui.cardHover() : Ui.card());
        // Sun or moon.
        Ui.round(context, bx + 8, fy + 2, 9, 9, 5, Ui.accent());
        if (!Ui.light()) Ui.round(context, bx + 11, fy + 1, 8, 8, 4, Ui.card());
        Ui.text(context, theme, bx + 22, fy + 2, Ui.text());
        hit(bx, fy - 3, w, 19, button -> Ui.toggleTheme());
    }

    private List<Module> visible() {
        String query = search.trim().toLowerCase(Locale.ROOT);
        List<Module> list = new ArrayList<>();
        for (Module m : Module.values()) {
            boolean match = query.isEmpty() ? m.tab == tab : m.title.toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(m);
        }
        return list;
    }

    private int modules(DrawContext context, int x, int y) {
        List<Module> list = visible();
        if (list.isEmpty()) Ui.centered(context, "Ничего не найдено", x + W / 2, y + 20, Ui.dim());
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int mx = x + 10 + (i % 2) * 223;
            int my = y + (i / 2) * 36;
            boolean over = hover(mx, my, 217, 31);
            float glow = animate("over" + m, over ? 1 : 0, 0);
            float on = animate("on" + m, m.enabled ? 1 : 0, m.enabled ? 1 : 0);
            if (over) hint = Info.of(m);

            Ui.round(context, mx, my, 217, 31, 8, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            if (on > 0) Ui.round(context, mx + 1, my + 9, 2, 13, 1, Ui.mix(Ui.accent() & 0xFFFFFF, Ui.accent(), on));
            Ui.text(context, binding == m ? "Нажми клавишу..." : m.title, mx + 11, my + 11,
                    Ui.mix(Ui.dim(), Ui.text(), Math.max(on, glow)));
            if (m.key >= 0 && binding != m) {
                String key = Hud.keyName(m.key);
                if (Ui.width(key) > 30) key = key.substring(0, Math.min(3, key.length()));
                Ui.text(context, key, mx + 142 - Ui.width(key), my + 11, Ui.dim());
            }
            // Three dots open the settings.
            boolean dots = hover(mx + 148, my + 6, 20, 19);
            for (int d = 0; d < 3; d++) {
                Ui.round(context, mx + 151 + d * 5, my + 14.5f, 2.5f, 2.5f, 1.5f, dots ? Ui.accent() : Ui.dim());
            }
            toggle(context, mx + 179, my + 8, on);

            contentHit(mx, my, 217, 31, button -> {
                if (button == 0) {
                    m.enabled = !m.enabled;
                    Extras.toggled(m.enabled);
                } else if (button == 1) {
                    editing = m;
                    switchView();
                } else if (button == 2) binding = m;
            });
            contentHit(mx + 148, my + 6, 20, 19, button -> {
                editing = m;
                switchView();
            });
        }
        return (list.size() + 1) / 2 * 36;
    }

    private void toggle(DrawContext context, int x, int y, float on) {
        Ui.round(context, x, y, 28, 15, 8, Ui.mix(Ui.off(), Ui.accent(), on));
        int knob = Ui.mix(Ui.light() ? 0xFFFFFFFF : 0xFF8494AA, Ui.onAccent(), on);
        Ui.round(context, x + 2.5f + 13 * ease(on), y + 2.5f, 10, 10, 5, knob);
    }

    private int settings(DrawContext context, int x, int y) {
        Module module = editing;
        hint = Info.of(module) + ". ЛКМ дальше, ПКМ назад";
        boolean back = hover(x + 10, y, 22, 20);
        Ui.round(context, x + 10, y, 22, 20, 7, back ? Ui.cardHover() : Ui.card());
        Ui.centered(context, "<", x + 21, y + 5, Ui.text());
        Ui.text(context, module.title, x + 40, y + 5, Ui.accent());
        contentHit(x + 10, y, Ui.width(module.title) + 34, 20, button -> {
            editing = null;
            switchView();
        });

        int rows = module.settings.length + 1;
        for (int i = 0; i < rows; i++) {
            int ry = y + 25 + i * 23;
            boolean bind = i == module.settings.length;
            Setting s = bind ? null : module.settings[i];
            String title = bind ? "Бинд" : s.title;
            String value = !bind ? s.value()
                    : binding == module ? "нажми клавишу..." : module.key < 0 ? "нет" : Hud.keyName(module.key);
            float glow = animate("row" + module + i, hover(x + 10, ry, W - 20, 20) ? 1 : 0, 0);
            Ui.round(context, x + 10, ry, W - 20, 20, 7, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            Ui.text(context, title, x + 20, ry + 5, Ui.dim());
            Ui.text(context, value, x + W - 20 - Ui.width(value), ry + 5, Ui.text());
            contentHit(x + 10, ry, W - 20, 20, button -> {
                if (bind) binding = module;
                else s.step(button == 1 ? -1 : 1);
            });
        }
        return 25 + rows * 23;
    }

    private int cosmetics(DrawContext context, int x, int y) {
        hint = "Выбери вещь, повторный клик снимает. Видно только тебе (F5)";
        int tx = x + 10;
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = Ui.width(c.title) + 14;
            if (c == category) Ui.round(context, tx, y, w, 19, 9, Ui.accent());
            else Ui.round(context, tx, y, w, 19, 9, hover(tx, y, w, 19) ? Ui.cardHover() : Ui.card());
            Ui.text(context, c.title, tx + 7, y + 5, c == category ? Ui.onAccent() : Ui.dim());
            contentHit(tx, y, w, 19, button -> {
                category = c;
                switchView();
            });
            tx += w + 4;
        }

        String color = "Цвет: " + Cosmetics.COLOR_NAMES[category.colorOption()];
        int colorWidth = Ui.width(color) + 26;
        int colorX = x + W - 10 - colorWidth;
        Ui.round(context, colorX, y, colorWidth, 19, 9, hover(colorX, y, colorWidth, 19) ? Ui.cardHover() : Ui.card());
        Ui.round(context, colorX + 7, y + 5, 9, 9, 5, 0xFF000000 | Cosmetics.color(category.colorOption()));
        Ui.text(context, color, colorX + 20, y + 5, Ui.text());
        contentHit(colorX, y, colorWidth, 19, button -> category.nextColor());

        for (int i = 0; i <= category.items.length; i++) {
            int item = i;
            int cx = x + 10 + (i % 4) * 111;
            int cy = y + 24 + (i / 4) * 54;
            boolean chosen = category.selected() == i;
            boolean over = hover(cx, cy, 107, 50);
            float glow = animate("tile" + category + i, over ? 1 : 0, 0);
            float picked = animate("pick" + category + i, chosen ? 1 : 0, chosen ? 1 : 0);
            if (over) hint = i == 0 ? "Снять вещь из этой категории" : Info.of(category, i - 1);

            if (picked > 0) {
                Ui.round(context, cx - 1.5f, cy - 1.5f, 110, 53, 9, Ui.mix(Ui.accent() & 0xFFFFFF, Ui.accent(), picked));
            }
            Ui.round(context, cx, cy, 107, 50, 8, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            if (i == 0) {
                Ui.centered(context, "Ничего", cx + 53, cy + 21, Ui.dim());
            } else {
                context.enableScissor(cx, cy, cx + 107, cy + 38);
                Preview.draw(context, category, i - 1, Cosmetics.color(category.colorOption()), cx + 53, cy + 21 - 2 * glow, 34);
                context.disableScissor();
                Ui.centered(context, category.items[i - 1], cx + 53, cy + 39, chosen ? Ui.text() : Ui.dim());
            }
            contentHit(cx, cy, 107, 50, button -> {
                int next = category.selected() == item ? 0 : item;
                category.select(next);
                Extras.toggled(next > 0);
            });
        }
        int bottom = 24 + (category.items.length / 4 + 1) * 54;

        if (category == Cosmetics.Category.GLASSES) {
            int hy = y + bottom + 2;
            Ui.text(context, "Высота очков: " + Cosmetics.glassesHeight(), x + 14, hy + 5, Ui.text());
            for (int i = 0; i < 2; i++) {
                int direction = i == 0 ? -1 : 1;
                int bx = x + 130 + i * 24;
                Ui.round(context, bx, hy, 20, 19, 7, hover(bx, hy, 20, 19) ? Ui.cardHover() : Ui.card());
                Ui.centered(context, i == 0 ? "-" : "+", bx + 10, hy + 5, Ui.text());
                contentHit(bx, hy, 20, 19, button -> Cosmetics.moveGlasses(direction));
            }
            bottom += 23;
        }
        return bottom;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double x = unscale(click.x(), width);
        double y = unscale(click.y(), height);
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
        if (skipChar || !input.isValidChar() || search.length() >= 30) return true;
        search += input.asString();
        editing = null;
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
