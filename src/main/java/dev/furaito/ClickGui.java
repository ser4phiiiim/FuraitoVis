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
    private static final int W = 500;
    private static final int H = 280;
    /** Width of the column with the sections. */
    private static final int SIDE = 112;
    /** Where the scrolling part of the window starts and ends. */
    private static final int TOP = 38;
    private static final int BOTTOM = H - 8;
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
        context.enableScissor(x + SIDE, y + TOP, x + W, y + BOTTOM);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int offset = Math.round(animate("scroll", scroll, 0));
        int slide = Math.round((1 - ease(shown)) * 24);
        int contentY = y + TOP + 2 - offset;
        int contentX = x + SIDE + slide;
        int height;
        if (tab == Module.Tab.COSMETICS && search.isEmpty()) height = cosmetics(context, contentX, contentY);
        else if (editing != null) height = settings(context, contentX, contentY);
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
    }

    private void header(DrawContext context, int x, int y) {
        Ui.round(context, x + 5, y + 5, SIDE - 10, H - 10, 9, Ui.card());
        // Paper plane made of two thin triangles.
        for (int i = 0; i < 12; i++) context.fill(x + 16 + i, y + 17 + i / 3, x + 17 + i, y + 24 - i / 2, Ui.accent());
        Ui.text(context, "Furaito", x + 34, y + 16, Ui.text());

        float selected = animate("tabY", 38 + tab.ordinal() * 24, 38 + tab.ordinal() * 24);
        Ui.round(context, x + 10, y + selected, SIDE - 20, 21, 7, Ui.accent());
        for (Module.Tab t : Module.Tab.values()) {
            int ty = y + 38 + t.ordinal() * 24;
            boolean here = t == tab && search.isEmpty();
            int on = 0;
            for (Module m : Module.values()) if (m.tab == t && m.enabled) on++;
            if (!here && over(x + 10, ty, SIDE - 20, 21)) Ui.round(context, x + 10, ty, SIDE - 20, 21, 7, Ui.cardHover());
            Ui.text(context, t.title, x + 18, ty + 6, t == tab ? Ui.onAccent() : Ui.dim());
            if (on > 0) {
                String count = String.valueOf(on);
                Ui.text(context, count, x + SIDE - 18 - Ui.width(count), ty + 6, t == tab ? Ui.onAccent() : Ui.dim());
            }
            hit(x + 10, ty, SIDE - 20, 21, button -> {
                tab = t;
                editing = null;
                search = "";
                switchView();
            });
        }

        Ui.text(context, search.isEmpty() ? tab.title : "Поиск", x + SIDE + 10, y + 16, Ui.text());
        int sx = x + W - 118;
        Ui.round(context, sx, y + 10, 108, 21, 7, Ui.card());
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        if (search.isEmpty()) Ui.text(context, "Начни печатать...", sx + 9, y + 16, Ui.dim());
        else {
            String tail = search;
            while (Ui.width(tail) > 86) tail = tail.substring(1);
            Ui.text(context, tail + (caret ? "_" : ""), sx + 9, y + 16, Ui.text());
        }

        if (tab == Module.Tab.HUD && search.isEmpty()) {
            String move = "Переместить HUD";
            int w = Ui.width(move) + 18;
            int mx = sx - w - 6;
            Ui.round(context, mx, y + 10, w, 21, 7, over(mx, y + 10, w, 21) ? Ui.mix(Ui.accent(), Ui.text(), 0.2f) : Ui.accent());
            Ui.text(context, move, mx + 9, y + 16, Ui.onAccent());
            if (over(mx, y + 10, w, 21)) hint = "Перетаскивай элементы HUD мышкой";
            hit(mx, y + 10, w, 21, button -> client.setScreen(new HudEditor()));
        }
    }

    /** Client colors and the theme at the bottom of the side column. */
    private void footer(DrawContext context, int x, int y) {
        for (int i = 0; i < Config.COLORS.length; i++) {
            int index = i;
            int cx = x + 17 + (i % 4) * 22;
            int cy = y + H - 76 + (i / 4) * 20;
            float chosen = animate("color" + i, Config.color == i ? 1 : 0, Config.color == i ? 1 : 0);
            if (chosen > 0) Ui.round(context, cx - 2 * chosen, cy - 2 * chosen, 12 + 4 * chosen, 12 + 4 * chosen, 9, Ui.text());
            Ui.round(context, cx - 0.5f, cy - 0.5f, 13, 13, 7, Ui.off());
            Ui.round(context, cx, cy, 12, 12, 6, 0xFF000000 | Config.COLORS[i]);
            if (over(cx - 3, cy - 3, 18, 18)) hint = COLOR_TITLES[i] + " цвет клиента";
            hit(cx - 3, cy - 3, 18, 18, button -> Config.color = index);
        }

        int by = y + H - 33;
        Ui.round(context, x + 10, by, SIDE - 20, 21, 7, over(x + 10, by, SIDE - 20, 21) ? Ui.cardHover() : Ui.window());
        // Sun or moon.
        Ui.round(context, x + 18, by + 6, 9, 9, 5, Ui.accent());
        if (!Ui.light()) Ui.round(context, x + 21, by + 5, 8, 8, 4, Ui.window());
        Ui.text(context, Ui.light() ? "Светлая" : "Тёмная", x + 33, by + 6, Ui.text());
        hit(x + 10, by, SIDE - 20, 21, button -> Ui.toggleTheme());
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

    /** Cuts the text so that it fits into the given width. */
    private static String fitText(String value, int width) {
        if (Ui.width(value) <= width) return value;
        while (value.length() > 1 && Ui.width(value + "...") > width) value = value.substring(0, value.length() - 1);
        return value + "...";
    }

    private int modules(DrawContext context, int x, int y) {
        List<Module> list = visible();
        int cardWidth = W - SIDE - 18;
        if (list.isEmpty()) Ui.centered(context, "Ничего не найдено", x + cardWidth / 2, y + 20, Ui.dim());
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int mx = x + 8;
            int my = y + i * 38;
            // Cards outside the window are not drawn at all.
            if (my + 34 < top() + TOP || my > top() + BOTTOM) continue;
            boolean over = hover(mx, my, cardWidth, 34);
            float glow = animate("over" + m, over ? 1 : 0, 0);
            float on = animate("on" + m, m.enabled ? 1 : 0, m.enabled ? 1 : 0);

            Ui.round(context, mx, my, cardWidth, 34, 8, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            if (on > 0) Ui.round(context, mx + 1, my + 9, 2, 16, 1, Ui.mix(Ui.accent() & 0xFFFFFF, Ui.accent(), on));
            Ui.text(context, binding == m ? "Нажми клавишу..." : m.title, mx + 12, my + 7,
                    Ui.mix(Ui.dim(), Ui.text(), Math.max(on, glow)));
            Ui.text(context, fitText(Info.of(m), cardWidth - 130), mx + 12, my + 20, Ui.dim());
            if (m.key >= 0 && binding != m) {
                String key = fitText(Hud.keyName(m.key), 40);
                int w = Ui.width(key) + 10;
                Ui.round(context, mx + cardWidth - 66 - w, my + 10, w, 15, 5, Ui.off());
                Ui.text(context, key, mx + cardWidth - 61 - w, my + 13, Ui.text());
            }
            // Three dots open the settings.
            if (m.settings.length > 0) {
                boolean dots = hover(mx + cardWidth - 64, my + 7, 24, 20);
                for (int d = 0; d < 3; d++) {
                    Ui.round(context, mx + cardWidth - 59 + d * 5, my + 16, 3, 3, 2, dots ? Ui.accent() : Ui.dim());
                }
            }
            toggle(context, mx + cardWidth - 36, my + 10, on);

            contentHit(mx, my, cardWidth, 34, button -> {
                if (button == 0) {
                    m.enabled = !m.enabled;
                    Extras.toggled(m.enabled);
                } else if (button == 1) {
                    editing = m;
                    switchView();
                } else if (button == 2) binding = m;
            });
            contentHit(mx + cardWidth - 64, my + 7, 24, 20, button -> {
                editing = m;
                switchView();
            });
        }
        return list.size() * 38;
    }

    private void toggle(DrawContext context, int x, int y, float on) {
        Ui.round(context, x, y, 28, 15, 8, Ui.mix(Ui.off(), Ui.accent(), on));
        int knob = Ui.mix(Ui.light() ? 0xFFFFFFFF : 0xFF8494AA, Ui.onAccent(), on);
        Ui.round(context, x + 2.5f + 13 * ease(on), y + 2.5f, 10, 10, 5, knob);
    }

    private int settings(DrawContext context, int x, int y) {
        Module module = editing;
        hint = "ЛКМ следующий вариант, ПКМ предыдущий";
        int cardWidth = W - SIDE - 18;
        boolean back = hover(x + 8, y, 24, 22);
        Ui.round(context, x + 8, y, 24, 22, 7, back ? Ui.cardHover() : Ui.card());
        Ui.centered(context, "<", x + 20, y + 6, Ui.text());
        Ui.text(context, module.title, x + 40, y + 6, Ui.accent());
        contentHit(x + 8, y, Ui.width(module.title) + 36, 22, button -> {
            editing = null;
            switchView();
        });
        Ui.text(context, fitText(Info.of(module), cardWidth), x + 10, y + 29, Ui.dim());

        int rows = module.settings.length + 1;
        for (int i = 0; i < rows; i++) {
            int ry = y + 42 + i * 24;
            boolean bind = i == module.settings.length;
            Setting s = bind ? null : module.settings[i];
            String title = bind ? "Бинд" : s.title;
            String value = !bind ? s.value()
                    : binding == module ? "нажми клавишу..." : module.key < 0 ? "нет" : Hud.keyName(module.key);
            float glow = animate("row" + module + i, hover(x + 8, ry, cardWidth, 21) ? 1 : 0, 0);
            Ui.round(context, x + 8, ry, cardWidth, 21, 7, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            Ui.text(context, title, x + 18, ry + 6, Ui.dim());
            Ui.text(context, value, x + cardWidth - 2 - Ui.width(value), ry + 6, Ui.text());
            contentHit(x + 8, ry, cardWidth, 21, button -> {
                if (bind) binding = module;
                else s.step(button == 1 ? -1 : 1);
            });
        }
        return 42 + rows * 24;
    }

    private int cosmetics(DrawContext context, int x, int y) {
        hint = "Выбери вещь, повторный клик снимает. Видно только тебе (F5)";
        boolean swords = category == Cosmetics.Category.SWORD;
        if (swords) hint = "Заменяет вид всех мечей в руке и инвентаре. Видно только тебе";
        int tx = x + 8;
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = Ui.width(c.title) + 12;
            if (c == category) Ui.round(context, tx, y, w, 19, 9, Ui.accent());
            else Ui.round(context, tx, y, w, 19, 9, hover(tx, y, w, 19) ? Ui.cardHover() : Ui.card());
            Ui.text(context, c.title, tx + 6, y + 5, c == category ? Ui.onAccent() : Ui.dim());
            contentHit(tx, y, w, 19, button -> {
                category = c;
                switchView();
            });
            tx += w + 3;
        }

        if (!swords) {
            String color = Cosmetics.COLOR_NAMES[category.colorOption()];
            int colorWidth = Ui.width(color) + 26;
            int colorX = x + W - SIDE - 10 - colorWidth;
            Ui.round(context, colorX, y, colorWidth, 19, 9, hover(colorX, y, colorWidth, 19) ? Ui.cardHover() : Ui.card());
            Ui.round(context, colorX + 7, y + 5, 9, 9, 5, 0xFF000000 | Cosmetics.color(category.colorOption()));
            Ui.text(context, color, colorX + 20, y + 5, Ui.text());
            contentHit(colorX, y, colorWidth, 19, button -> category.nextColor());
        }

        for (int i = 0; i <= category.items.length; i++) {
            int item = i;
            int cx = x + 8 + (i % 4) * 93;
            int cy = y + 25 + (i / 4) * 58;
            if (cy + 54 < top() + TOP || cy > top() + BOTTOM) continue;
            boolean chosen = category.selected() == i;
            boolean over = hover(cx, cy, 89, 54);
            float glow = animate("tile" + category + i, over ? 1 : 0, 0);
            float picked = animate("pick" + category + i, chosen ? 1 : 0, chosen ? 1 : 0);
            if (over) hint = i == 0 ? "Снять вещь из этой категории" : Info.of(category, i - 1);

            if (picked > 0) {
                Ui.round(context, cx - 1.5f, cy - 1.5f, 92, 57, 9, Ui.mix(Ui.accent() & 0xFFFFFF, Ui.accent(), picked));
            }
            Ui.round(context, cx, cy, 89, 54, 8, Ui.mix(Ui.card(), Ui.cardHover(), glow));
            if (i == 0) {
                Ui.centered(context, "Ничего", cx + 44, cy + 23, Ui.dim());
            } else {
                if (swords) {
                    context.getMatrices().pushMatrix();
                    context.getMatrices().translate(cx + 44, cy + 22 - 2 * glow);
                    context.getMatrices().scale(2, 2);
                    context.drawItem(Swords.preview(i - 1), -8, -8);
                    context.getMatrices().popMatrix();
                } else {
                    context.enableScissor(cx, cy, cx + 89, cy + 41);
                    Preview.draw(context, category, i - 1, Cosmetics.color(category.colorOption()), cx + 44, cy + 23 - 2 * glow, 36);
                    context.disableScissor();
                }
                Ui.centered(context, category.items[i - 1], cx + 44, cy + 43, chosen ? Ui.text() : Ui.dim());
            }
            contentHit(cx, cy, 89, 54, button -> {
                int next = category.selected() == item ? 0 : item;
                category.select(next);
                Extras.toggled(next > 0);
            });
        }
        int bottom = 25 + (category.items.length / 4 + 1) * 58;

        if (category == Cosmetics.Category.GLASSES) {
            int hy = y + bottom + 2;
            Ui.text(context, "Высота очков: " + Cosmetics.glassesHeight(), x + 12, hy + 5, Ui.text());
            for (int i = 0; i < 2; i++) {
                int direction = i == 0 ? -1 : 1;
                int bx = x + 128 + i * 24;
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
