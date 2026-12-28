package dev.furaito;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClickGui extends Screen {
    private static final int W = 440;
    private static final int H = 240;
    private static Module.Tab tab = Module.Tab.VISUALS;
    private TextFieldWidget search;
    /** Module whose settings are open, or null for the module list. */
    private Module editing;
    /** Cosmetic category whose catalog is open, or null. */
    private Module catalog;
    /** Module waiting for a key to be bound, or null. */
    private Module binding;
    private static Cosmetics.Category category = Cosmetics.Category.HAT;

    public ClickGui() {
        super(Text.literal("Furaito Visuals"));
    }

    private int left() { return (width - W) / 2; }

    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, left() + W - 88, top() + 8, 80, 16, Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Поиск"));
        search.setChangedListener(text -> {
            if (!text.isEmpty()) {
                catalog = null;
                editing = null;
            }
        });
        addDrawableChild(search);
    }

    private List<Module> visible() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Module> list = new ArrayList<>();
        for (Module m : Module.values()) {
            boolean match = query.isEmpty() ? m.tab == tab : m.title.toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(m);
        }
        return list;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        int accent = Config.accent();
        context.fill(x, y, x + W, y + H, 0xF2111A26);
        context.fill(x, y + 32, x + W, y + 33, 0xFF203043);
        context.drawTextWithShadow(textRenderer, "Furaito", x + 12, y + 12, accent);

        int tx = x + 70;
        for (Module.Tab t : Module.Tab.values()) {
            int tw = textRenderer.getWidth(t.title) + 16;
            if (t == tab) context.fill(tx, y + 8, tx + tw, y + 24, 0xFF1D2A3B);
            context.drawTextWithShadow(textRenderer, t.title, tx + 8, y + 12, t == tab ? 0xFFEEF4FB : 0xFF8FA3BA);
            tx += tw + 4;
        }

        String hint = "ЛКМ включить, ПКМ настройки, СКМ бинд";
        if (cosmetics()) {
            cosmeticsPage(context, mouseX, mouseY, x, y, accent);
            hint = "Выбери вещь. Видно только тебе, от третьего лица (F5)";
        } else if (editing != null) {
            hint = Info.of(editing);
            context.drawTextWithShadow(textRenderer, "< " + editing.title, x + 12, y + 42, accent);
            for (int i = 0; i < editing.settings.length; i++) {
                Setting s = editing.settings[i];
                row(context, x, y + 56 + i * 18, s.title, s.value());
            }
            String key = binding == editing ? "нажми клавишу..." : editing.key < 0 ? "нет" : Hud.keyName(editing.key);
            row(context, x, y + 56 + editing.settings.length * 18, "Бинд", key);
        } else if (catalog != null) {
            drawCatalog(context, x, y, mouseX, mouseY);
        } else {
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                if (inside(mouseX, mouseY, x + 8 + (i % 2) * 214, y + 40 + (i / 2) * 28, 210, 24)) hint = Info.of(m);
                int mx = x + 8 + (i % 2) * 214;
                int my = y + 40 + (i / 2) * 28;
                context.fill(mx, my, mx + 210, my + 24, m.enabled ? 0xFF1A2636 : 0xFF0D141E);
                context.drawTextWithShadow(textRenderer, binding == m ? "Нажми клавишу..." : m.title, mx + 8, my + 8, 0xFFEEF4FB);
                if (m.key >= 0 && binding != m && m.tab != Module.Tab.COSMETICS) {
                    String key = Hud.keyName(m.key);
                    if (textRenderer.getWidth(key) > 34) key = textRenderer.trimToWidth(key, 34);
                    context.drawTextWithShadow(textRenderer, key, mx + 176 - textRenderer.getWidth(key), my + 8, 0xFF8FA3BA);
                }
                if (m.tab == Module.Tab.COSMETICS) {
                    String chosen = m.enabled ? m.settings[Cosmetics.typeSetting(m)].value() : "нет";
                    context.drawTextWithShadow(textRenderer, chosen + " >", mx + 202 - textRenderer.getWidth(chosen + " >"), my + 8,
                            m.enabled ? accent : 0xFF8FA3BA);
                    continue;
                }
                int sx = mx + 180;
                context.fill(sx, my + 7, sx + 22, my + 17, m.enabled ? accent : 0xFF2A3A4F);
                int knob = m.enabled ? sx + 13 : sx + 1;
                context.fill(knob, my + 8, knob + 8, my + 16, 0xFFFFFFFF);
            }
        }

        context.drawTextWithShadow(textRenderer, "Цвет клиента", x + 12, y + H - 18, 0xFF8FA3BA);
        int hintWidth = textRenderer.getWidth(hint);
        context.fill(x + (W - hintWidth) / 2 - 8, y + H + 3, x + (W + hintWidth) / 2 + 8, y + H + 17, 0xF2111A26);
        context.drawCenteredTextWithShadow(textRenderer, hint, x + W / 2, y + H + 6, 0xFFEEF4FB);
        for (int i = 0; i < Config.COLORS.length; i++) {
            int cx = x + W - 100 + i * 18;
            if (i == Config.color) context.fill(cx - 2, y + H - 22, cx + 14, y + H - 6, 0xFFFFFFFF);
            context.fill(cx, y + H - 20, cx + 12, y + H - 8, 0xFF000000 | Config.COLORS[i]);
        }
    }

    /** Tiles of the catalog: "off" first, then every type, five in a row. */
    private void drawCatalog(DrawContext context, int x, int y, int mouseX, int mouseY) {
        Setting types = catalog.settings[Cosmetics.typeSetting(catalog)];
        context.drawTextWithShadow(textRenderer, "< " + catalog.title, x + 12, y + 42, Config.accent());
        String more = "цвет и настройки >";
        context.drawTextWithShadow(textRenderer, more, x + W - 12 - textRenderer.getWidth(more), y + 42, 0xFF8FA3BA);
        for (int i = 0; i <= types.values.length; i++) {
            int tx = x + 8 + (i % 5) * 85;
            int ty = y + 56 + (i / 5) * 74;
            boolean chosen = i == 0 ? !catalog.enabled : catalog.enabled && types.index == i - 1;
            boolean hover = inside(mouseX, mouseY, tx, ty, 82, 70);
            if (chosen) context.fill(tx - 1, ty - 1, tx + 83, ty + 71, Config.accent());
            context.fill(tx, ty, tx + 82, ty + 70, hover ? 0xFF2A3D54 : 0xFF1A2636);
            if (i == 0) context.drawCenteredTextWithShadow(textRenderer, "X", tx + 41, ty + 24, 0xFF8FA3BA);
            else Preview.draw(context, catalog, i - 1, tx + 4, ty + 4, 74, 50);
            context.drawCenteredTextWithShadow(textRenderer, i == 0 ? "Выкл" : types.values[i - 1], tx + 41, ty + 58, 0xFFEEF4FB);
        }
    }

    private boolean cosmetics() {
        return tab == Module.Tab.COSMETICS && search.getText().trim().isEmpty();
    }

    private void cosmeticsPage(DrawContext context, int mouseX, int mouseY, int x, int y, int accent) {
        int tx = x + 8;
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = textRenderer.getWidth(c.title) + 12;
            if (c == category) context.fill(tx, y + 38, tx + w, y + 54, 0xFF1D2A3B);
            context.drawTextWithShadow(textRenderer, c.title, tx + 6, y + 42, c == category ? accent : 0xFF8FA3BA);
            tx += w + 2;
        }
        String color = "Цвет: " + Cosmetics.COLOR_NAMES[category.colorOption()];
        context.drawTextWithShadow(textRenderer, color, x + W - 8 - textRenderer.getWidth(color), y + 42, 0xFFEEF4FB);

        for (int i = 0; i <= category.items.length; i++) {
            int cx = x + 8 + (i % 4) * 107;
            int cy = y + 58 + (i / 4) * 51;
            boolean chosen = category.selected() == i;
            boolean over = inside(mouseX, mouseY, cx, cy, 103, 48);
            if (chosen) context.fill(cx - 1, cy - 1, cx + 104, cy + 49, accent);
            context.fill(cx, cy, cx + 103, cy + 48, over || chosen ? 0xFF1A2636 : 0xFF0D141E);
            if (i == 0) {
                context.drawCenteredTextWithShadow(textRenderer, "Ничего", cx + 51, cy + 20, 0xFF8FA3BA);
                continue;
            }
            context.enableScissor(cx, cy, cx + 103, cy + 37);
            Preview.draw(context, category, i - 1, Cosmetics.color(category.colorOption()), cx + 51, cy + 19, 36);
            context.disableScissor();
            context.drawCenteredTextWithShadow(textRenderer, category.items[i - 1], cx + 51, cy + 38, 0xFFEEF4FB);
        }

        if (category == Cosmetics.Category.GLASSES) {
            context.drawTextWithShadow(textRenderer, "Высота:  [-]  " + Cosmetics.glassesHeight() + "  [+]", x + 12, y + 166, 0xFFEEF4FB);
        }
    }

    private boolean cosmeticsClick(double mouseX, double mouseY, int x, int y) {
        int tx = x + 8;
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = textRenderer.getWidth(c.title) + 12;
            if (inside(mouseX, mouseY, tx, y + 38, w, 16)) {
                category = c;
                return true;
            }
            tx += w + 2;
        }
        int colorWidth = textRenderer.getWidth("Цвет: " + Cosmetics.COLOR_NAMES[category.colorOption()]);
        if (inside(mouseX, mouseY, x + W - 8 - colorWidth, y + 38, colorWidth, 16)) {
            category.nextColor();
            return true;
        }
        for (int i = 0; i <= category.items.length; i++) {
            if (inside(mouseX, mouseY, x + 8 + (i % 4) * 107, y + 58 + (i / 4) * 51, 103, 48)) {
                category.select(i);
                Extras.toggled(i > 0);
                return true;
            }
        }
        if (category == Cosmetics.Category.GLASSES) {
            int minus = x + 12 + textRenderer.getWidth("Высота:  ");
            int plus = x + 12 + textRenderer.getWidth("Высота:  [-]  " + Cosmetics.glassesHeight() + "  ");
            int w = textRenderer.getWidth("[+]");
            if (inside(mouseX, mouseY, minus, y + 163, w, 14)) {
                Cosmetics.moveGlasses(-1);
                return true;
            }
            if (inside(mouseX, mouseY, plus, y + 163, w, 14)) {
                Cosmetics.moveGlasses(1);
                return true;
            }
        }
        return false;
    }

    private void row(DrawContext context, int x, int y, String name, String value) {
        context.fill(x + 8, y, x + W - 8, y + 16, 0xFF0D141E);
        context.drawTextWithShadow(textRenderer, name, x + 14, y + 4, 0xFF8FA3BA);
        context.drawTextWithShadow(textRenderer, value, x + W - 14 - textRenderer.getWidth(value), y + 4, 0xFFEEF4FB);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        int x = left();
        int y = top();

        if (button == 0) {
            int tx = x + 70;
            for (Module.Tab t : Module.Tab.values()) {
                int tw = textRenderer.getWidth(t.title) + 16;
                if (inside(mouseX, mouseY, tx, y + 8, tw, 16)) {
                    tab = t;
                    editing = null;
                    catalog = null;
                    binding = null;
                    search.setText("");
                    return true;
                }
                tx += tw + 4;
            }
            for (int i = 0; i < Config.COLORS.length; i++) {
                if (inside(mouseX, mouseY, x + W - 100 + i * 18, y + H - 20, 12, 12)) {
                    Config.color = i;
                    return true;
                }
            }
        }

        if (cosmetics()) {
            if (button == 0 && cosmeticsClick(mouseX, mouseY, x, y)) return true;
        } else if (editing != null) {
            if (button == 0 && inside(mouseX, mouseY, x + 8, y + 38, 150, 16)) {
                editing = null;
                binding = null;
                return true;
            }
            for (int i = 0; i < editing.settings.length; i++) {
                if (inside(mouseX, mouseY, x + 8, y + 56 + i * 18, W - 16, 16)) {
                    editing.settings[i].step(button == 1 ? -1 : 1);
                    return true;
                }
            }
            if (inside(mouseX, mouseY, x + 8, y + 56 + editing.settings.length * 18, W - 16, 16)) {
                binding = editing;
                return true;
            }
        } else if (catalog != null) {
            if (button == 0 && inside(mouseX, mouseY, x + 8, y + 38, 150, 16)) {
                catalog = null;
                return true;
            }
            if (button == 0 && inside(mouseX, mouseY, x + W - 130, y + 38, 122, 16)) {
                editing = catalog;
                return true;
            }
            Setting types = catalog.settings[Cosmetics.typeSetting(catalog)];
            for (int i = 0; button == 0 && i <= types.values.length; i++) {
                if (!inside(mouseX, mouseY, x + 8 + (i % 5) * 85, y + 56 + (i / 5) * 74, 82, 70)) continue;
                catalog.enabled = i > 0;
                if (i > 0) types.index = i - 1;
                Extras.toggled(catalog.enabled);
                return true;
            }
        } else {
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                if (!inside(mouseX, mouseY, x + 8 + (i % 2) * 214, y + 40 + (i / 2) * 28, 210, 24)) continue;
                Module m = list.get(i);
                if (button == 0 && m.tab == Module.Tab.COSMETICS) {
                    catalog = m;
                } else if (button == 0) {
                    m.enabled = !m.enabled;
                    Extras.toggled(m.enabled);
                } else if (button == 1) editing = m;
                else if (button == 2) binding = m;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (binding != null) {
            int code = input.key();
            // Esc and Delete remove the bind.
            binding.key = code == GLFW.GLFW_KEY_ESCAPE || code == GLFW.GLFW_KEY_DELETE ? -1 : code;
            binding = null;
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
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
