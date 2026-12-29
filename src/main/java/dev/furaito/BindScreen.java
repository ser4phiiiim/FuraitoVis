package dev.furaito;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** A drawn keyboard and mouse: shows what every key does and binds modules, commands and messages. */
public class BindScreen extends Page {
    private record Key(String label, int code, float x, float y, float w) {}

    private static final float UNIT = 23;
    private static final List<Key> KEYS = new ArrayList<>();

    /** A row is a list of label, GLFW code, width in units; a code of 0 is a gap. */
    private static void row(float y, Object... keys) {
        float x = 0;
        for (int i = 0; i < keys.length; i += 3) {
            float w = ((Number) keys[i + 2]).floatValue();
            if ((int) keys[i + 1] != 0) KEYS.add(new Key((String) keys[i], (int) keys[i + 1], x, y, w));
            x += w;
        }
    }

    static {
        row(0, "Esc", 0, 2, "F1", GLFW.GLFW_KEY_F1, 1, "F2", GLFW.GLFW_KEY_F2, 1, "F3", GLFW.GLFW_KEY_F3, 1,
                "F4", GLFW.GLFW_KEY_F4, 1, "F5", GLFW.GLFW_KEY_F5, 1, "F6", GLFW.GLFW_KEY_F6, 1, "F7", GLFW.GLFW_KEY_F7, 1,
                "F8", GLFW.GLFW_KEY_F8, 1, "F9", GLFW.GLFW_KEY_F9, 1, "F10", GLFW.GLFW_KEY_F10, 1,
                "F11", GLFW.GLFW_KEY_F11, 1, "F12", GLFW.GLFW_KEY_F12, 1);
        row(1.15f, "`", GLFW.GLFW_KEY_GRAVE_ACCENT, 1, "1", GLFW.GLFW_KEY_1, 1, "2", GLFW.GLFW_KEY_2, 1,
                "3", GLFW.GLFW_KEY_3, 1, "4", GLFW.GLFW_KEY_4, 1, "5", GLFW.GLFW_KEY_5, 1, "6", GLFW.GLFW_KEY_6, 1,
                "7", GLFW.GLFW_KEY_7, 1, "8", GLFW.GLFW_KEY_8, 1, "9", GLFW.GLFW_KEY_9, 1, "0", GLFW.GLFW_KEY_0, 1,
                "-", GLFW.GLFW_KEY_MINUS, 1, "=", GLFW.GLFW_KEY_EQUAL, 1, "Back", GLFW.GLFW_KEY_BACKSPACE, 2,
                "", 0, 0.3f, "Ins", GLFW.GLFW_KEY_INSERT, 1, "Home", GLFW.GLFW_KEY_HOME, 1, "PgU", GLFW.GLFW_KEY_PAGE_UP, 1);
        row(2.15f, "Tab", GLFW.GLFW_KEY_TAB, 1.5f, "Q", GLFW.GLFW_KEY_Q, 1, "W", GLFW.GLFW_KEY_W, 1, "E", GLFW.GLFW_KEY_E, 1,
                "R", GLFW.GLFW_KEY_R, 1, "T", GLFW.GLFW_KEY_T, 1, "Y", GLFW.GLFW_KEY_Y, 1, "U", GLFW.GLFW_KEY_U, 1,
                "I", GLFW.GLFW_KEY_I, 1, "O", GLFW.GLFW_KEY_O, 1, "P", GLFW.GLFW_KEY_P, 1,
                "[", GLFW.GLFW_KEY_LEFT_BRACKET, 1, "]", GLFW.GLFW_KEY_RIGHT_BRACKET, 1, "\\", GLFW.GLFW_KEY_BACKSLASH, 1.5f,
                "", 0, 0.3f, "Del", GLFW.GLFW_KEY_DELETE, 1, "End", GLFW.GLFW_KEY_END, 1, "PgD", GLFW.GLFW_KEY_PAGE_DOWN, 1);
        row(3.15f, "Caps", GLFW.GLFW_KEY_CAPS_LOCK, 1.75f, "A", GLFW.GLFW_KEY_A, 1, "S", GLFW.GLFW_KEY_S, 1,
                "D", GLFW.GLFW_KEY_D, 1, "F", GLFW.GLFW_KEY_F, 1, "G", GLFW.GLFW_KEY_G, 1, "H", GLFW.GLFW_KEY_H, 1,
                "J", GLFW.GLFW_KEY_J, 1, "K", GLFW.GLFW_KEY_K, 1, "L", GLFW.GLFW_KEY_L, 1, ";", GLFW.GLFW_KEY_SEMICOLON, 1,
                "'", GLFW.GLFW_KEY_APOSTROPHE, 1, "Enter", GLFW.GLFW_KEY_ENTER, 2.25f);
        row(4.15f, "Shift", GLFW.GLFW_KEY_LEFT_SHIFT, 2.25f, "Z", GLFW.GLFW_KEY_Z, 1, "X", GLFW.GLFW_KEY_X, 1,
                "C", GLFW.GLFW_KEY_C, 1, "V", GLFW.GLFW_KEY_V, 1, "B", GLFW.GLFW_KEY_B, 1, "N", GLFW.GLFW_KEY_N, 1,
                "M", GLFW.GLFW_KEY_M, 1, ",", GLFW.GLFW_KEY_COMMA, 1, ".", GLFW.GLFW_KEY_PERIOD, 1,
                "/", GLFW.GLFW_KEY_SLASH, 1, "RShift", GLFW.GLFW_KEY_RIGHT_SHIFT, 2.75f,
                "", 0, 1.3f, "Up", GLFW.GLFW_KEY_UP, 1);
        row(5.15f, "Ctrl", GLFW.GLFW_KEY_LEFT_CONTROL, 1.5f, "Win", GLFW.GLFW_KEY_LEFT_SUPER, 1.25f,
                "Alt", GLFW.GLFW_KEY_LEFT_ALT, 1.25f, "Space", GLFW.GLFW_KEY_SPACE, 7, "RAlt", GLFW.GLFW_KEY_RIGHT_ALT, 1.5f,
                "Menu", GLFW.GLFW_KEY_MENU, 1, "RCtrl", GLFW.GLFW_KEY_RIGHT_CONTROL, 1.5f,
                "", 0, 0.3f, "Left", GLFW.GLFW_KEY_LEFT, 1, "Down", GLFW.GLFW_KEY_DOWN, 1, "Right", GLFW.GLFW_KEY_RIGHT, 1);
    }

    private final Screen parent;
    private int chosen = -1;

    public BindScreen(Screen parent) {
        super("Keybinds");
        this.parent = parent;
    }

    @Override
    protected boolean fullScreen() {
        return true;
    }

    /** The game stays visible behind. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB0000000);
    }

    private void choose(int code) {
        chosen = code;
        set("macro", Binds.macro(code));
    }

    /** The names of the game's own actions on this key. */
    private String vanilla(int code) {
        InputUtil.Type type = code >= Binds.MOUSE ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM;
        int raw = code >= Binds.MOUSE ? code - Binds.MOUSE : code;
        StringBuilder names = new StringBuilder();
        for (KeyBinding binding : client.options.allKeys) {
            InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
            if (key.getCategory() != type || key.getCode() != raw) continue;
            if (!names.isEmpty()) names.append(", ");
            names.append(I18n.translate(binding.getId()));
        }
        return names.toString();
    }

    private boolean ours(int code) {
        if (!Binds.macro(code).isEmpty()) return true;
        for (Module m : Module.values()) if (m.key == code) return true;
        return false;
    }

    private void key(DrawContext context, String label, int code, float x, float y, float w, float h) {
        boolean hover = over(x, y, w, h);
        float glow = animate("key" + code, hover || chosen == code ? 1 : 0);
        boolean mine = ours(code);
        int base = mine ? Ui.fade(Ui.accent(), 0.85f) : !vanilla(code).isEmpty() ? 0x804A6A9A : 0x30FFFFFF;
        Ui.round(context, x, y - glow, w, h, 5, Ui.mix(base, mine ? Ui.accent() : 0x90FFFFFF, glow * 0.6f));
        if (chosen == code) Ui.round(context, x + 3, y + h - 3 - glow, w - 6, 1.5f, 1, mine ? Ui.onAccent() : 0xFFFFFFFF);
        Ui.centered(context, label, (int) (x + w / 2), (int) (y + h / 2 - 4 - glow), mine ? Ui.onAccent() : 0xFFFFFFFF);
        hit(x, y, w, h, () -> choose(code));
    }

    @Override
    protected void draw(DrawContext context) {
        // Panes here lie over the game, not over the menu picture.
        Backgrounds.behind = false;
        float left = vw / 2 - 268;
        float top = 36;
        Ui.centered(context, "Keybinds", (int) (vw / 2), 12, Ui.fade(0xFFFFFFFF, appear(0)));
        button(context, "Назад", left, 6, 60, false, () -> leave(parent));
        Ui.glass(context, left - 8, top - 8, 552, UNIT * 6.15f + 14, 12, 0xC0101014);
        float p = appear(60);
        for (Key k : KEYS) {
            key(context, k.label, k.code, left + k.x * UNIT, top + k.y * UNIT + (1 - p) * 14, k.w * UNIT - 2, UNIT - 2);
        }

        // The mouse: left and right buttons only show the game's actions.
        float mx = left + 448;
        float my = top + (1 - p) * 14;
        Ui.round(context, mx, my, 84, 130, 40, 0x28FFFFFF);
        Ui.round(context, mx + 4, my + 6, 34, 46, 14, vanilla(Binds.MOUSE).isEmpty() ? 0x30FFFFFF : 0x804A6A9A);
        Ui.round(context, mx + 46, my + 6, 34, 46, 14, vanilla(Binds.MOUSE + 1).isEmpty() ? 0x30FFFFFF : 0x804A6A9A);
        Ui.centered(context, "ЛКМ", (int) mx + 21, (int) my + 24, 0xB0FFFFFF);
        Ui.centered(context, "ПКМ", (int) mx + 63, (int) my + 24, 0xB0FFFFFF);
        key(context, "3", Binds.MOUSE + 2, mx + 35, my + 14, 14, 30);
        key(context, "M5", Binds.MOUSE + 4, mx - 8, my + 58, 26, 18);
        key(context, "M4", Binds.MOUSE + 3, mx - 8, my + 80, 26, 18);

        float py = top + UNIT * 6.15f + 14;
        Ui.glass(context, left - 8, py, 552, vh - py - 6, 12, 0xC0101014);
        if (chosen < 0) {
            Ui.centered(context, "Нажми на клавишу или кнопку мыши", (int) (vw / 2), (int) py + 30, 0xFFFFFFFF);
            Ui.centered(context, "Цветные: твои бинды. Синие: заняты самой игрой", (int) (vw / 2), (int) py + 46, 0xA0FFFFFF);
            return;
        }
        Binds.setMacro(chosen, value("macro").trim().isEmpty() ? "" : value("macro"));
        String game = vanilla(chosen);
        Ui.text(context, cut(Hud.keyName(chosen) + (game.isEmpty() ? "" : "  (в игре: " + game + ")"), 536),
                (int) left, (int) py + 6, 0xFFFFFFFF);
        field(context, "macro", "Команда (/home) или сообщение в чат", left, py + 18, 440);
        button(context, "Очистить", left + 448, py + 18, 88, false, () -> {
            set("macro", "");
            Binds.setMacro(chosen, "");
            for (Module m : Module.values()) if (m.key == chosen) m.key = -1;
        });
        Module[] modules = Module.values();
        int columns = 6;
        int rows = (modules.length + columns - 1) / columns;
        float step = Math.min(17, (vh - py - 54) / rows);
        for (int i = 0; i < modules.length; i++) {
            Module m = modules[i];
            float x = left + (i % columns) * 90;
            float y = py + 43 + (i / columns) * step;
            boolean bound = m.key == chosen;
            boolean hover = over(x, y, 87, step - 2);
            Ui.round(context, x, y, 87, step - 2, 5, bound ? Ui.accent() : hover ? 0x50FFFFFF : 0x24FFFFFF);
            Ui.centered(context, cut(m.title, 82), (int) x + 43, (int) (y + (step - 2) / 2 - 4), bound ? Ui.onAccent() : 0xFFFFFFFF);
            hit(x, y, 87, step - 2, () -> m.key = bound ? -1 : chosen);
        }
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public void close() {
        leave(parent);
    }
}
