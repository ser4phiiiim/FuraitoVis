package dev.neko;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A screen in the style of the menu: one window in the middle, buttons and text fields. */
public abstract class Page extends Screen {
    protected static final int W = 400;
    protected static final int H = 232;

    private record Hit(float x, float y, float w, float h, Runnable action) {}

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, String> fields = new HashMap<>();
    private String focus;
    private int mouseX;
    private int mouseY;
    protected float scroll;
    protected float maxScroll;
    private final Map<String, Float> animations = new HashMap<>();
    private long openedAt;
    private long leftAt;
    private Screen next;
    private long lastFrame;
    private float step;
    /** Size of the drawing area of a full screen page. */
    protected float vw, vh;

    protected Page(String title) {
        super(Text.literal(title));
    }

    /** Draws the content; the window starts at (0, 0). */
    protected abstract void draw(DrawContext context);

    /** A full screen page has no window and draws on the whole screen, 360 units high. */
    protected boolean fullScreen() {
        return false;
    }

    private float fit() {
        if (fullScreen()) return Math.min(height / 360f, width / 560f);
        return Math.min(1.15f, Math.min((width - 8f) / W, (height - 8f) / H));
    }

    private float left() {
        return fullScreen() ? 0 : (width - W * fit()) / 2;
    }

    private float top() {
        return fullScreen() ? 0 : (height - H * fit()) / 2;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        Backgrounds.draw(context, width, height);
    }

    /** 0 to 1 after the screen is opened, with a delay, slowing down at the end. */
    protected float appear(int delay) {
        if (Ui.option("animations", 0, 2) == 1) return 1;
        float p = Math.max(0, Math.min(1, (System.currentTimeMillis() - openedAt - delay) / 320f));
        return (1 - (1 - p) * (1 - p) * (1 - p)) * (1 - leaving());
    }

    private static final int LEAVE = 160;

    /** 0 to 1 while the screen goes away. */
    private float leaving() {
        if (leftAt == 0) return 0;
        float p = Math.min(1, (System.currentTimeMillis() - leftAt) / (float) LEAVE);
        return p * p;
    }

    /** Plays the closing animation and then shows the next screen (null: back to the game). */
    protected void leave(Screen screen) {
        if (Ui.option("animations", 0, 2) == 1) {
            client.setScreen(screen);
        } else if (leftAt == 0) {
            next = screen;
            leftAt = System.currentTimeMillis();
        }
    }

    /** A value that moves smoothly towards the target. */
    protected float animate(String key, float target) {
        float value = animations.getOrDefault(key, target);
        value += (target - value) * Math.min(1f, step * 14);
        if (Math.abs(target - value) < 0.002f || Ui.option("animations", 0, 2) == 1) value = target;
        animations.put(key, value);
        return value;
    }

    @Override
    public void render(DrawContext context, int rawX, int rawY, float delta) {
        long now = System.currentTimeMillis();
        if (openedAt == 0) openedAt = now;
        step = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        super.render(context, rawX, rawY, delta);
        float scale = fit();
        vw = width / scale;
        vh = height / scale;
        mouseX = (int) ((rawX - left()) / scale);
        mouseY = (int) ((rawY - top()) / scale);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        hits.clear();
        Backgrounds.behind = true;
        context.getMatrices().pushMatrix();
        float shrink = fullScreen() ? 1 : 1 - 0.08f * leaving();
        context.getMatrices().translate(width / 2f * (1 - shrink), height / 2f * (1 - shrink));
        context.getMatrices().scale(shrink, shrink);
        context.getMatrices().translate(left(), top() + (fullScreen() ? 0 : (1 - appear(0)) * 16));
        context.getMatrices().scale(scale, scale);
        if (!fullScreen()) Ui.glass(context, 0, 0, W, H, 12, Ui.window());
        draw(context);
        context.getMatrices().popMatrix();
        Backgrounds.behind = false;
        if (leftAt != 0) {
            context.fill(0, 0, width, height, Ui.fade(0x90000000, leaving()));
            if (System.currentTimeMillis() - leftAt >= LEAVE) client.setScreen(next);
        }
    }

    protected boolean over(float x, float y, float w, float h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    protected void hit(float x, float y, float w, float h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    /** The bar with the sections on top of the full screen menus. */
    protected void topbar(DrawContext context, int active, Screen home) {
        context.fillGradient(0, 0, (int) vw + 1, 44, 0xC0080A12, 0x00080A12);
        Ui.icon(context, "cat", 12, 9, 15, Ui.accent());
        Ui.title(context, "Neko", 32, 13, 0xFFFFFFFF);
        String[] tabs = {"Главная", "Миры", "Серверы", "Друзья", "Настройки"};
        float total = 0;
        for (String tab : tabs) total += Ui.width(tab) + 22;
        float x = vw / 2 - total / 2;
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            float w = Ui.width(tabs[i]) + 22;
            float glow = animate("tab" + i, i == active || over(x, 6, w, 24) ? 1 : 0);
            Ui.text(context, tabs[i], (int) x + 11, 14, Ui.mix(0xA0FFFFFF, 0xFFFFFFFF, glow));
            if (i == active) Ui.round(context, x + 11, 27, w - 22, 2, 1, Ui.accent());
            hit(x, 6, w, 24, () -> {
                if (index == active) return;
                client.setScreen(switch (index) {
                    case 1 -> new WorldScreen(home);
                    case 2 -> new ServerScreen(home);
                    case 3 -> new SocialScreen(this);
                    case 4 -> new net.minecraft.client.gui.screen.option.OptionsScreen(this, client.options);
                    default -> home;
                });
            });
            x += w;
        }
        String name = playerName();
        Ui.text(context, cut(name, 100), (int) vw - 40 - Ui.width(cut(name, 100)), 14, 0xFFFFFFFF);
        boolean hover = over(vw - 30, 8, 20, 20);
        Ui.round(context, vw - 30, 8, 20, 20, 6, hover ? 0x90FF5C66 : 0x30FFFFFF);
        Ui.icon(context, "close", (int) vw - 25, 13, 10, 0xFFFFFFFF);
        hit(vw - 30, 8, 20, 20, () -> client.scheduleStop());
    }

    protected String playerName() {
        String name = Config.extra.getProperty("opt.name", "");
        return name.isEmpty() ? client.getSession().getUsername() : name;
    }

    protected void header(DrawContext context, String title, Screen back) {
        Ui.icon(context, "cat", 12, 11, 13, Ui.accent());
        Ui.title(context, title, 31, 14, Ui.text());
        button(context, "Назад", W - 58, 7, 50, false, () -> leave(back));
    }

    protected void button(DrawContext context, String label, float x, float y, float w, boolean accent, Runnable action) {
        boolean hover = over(x, y, w, 20);
        if (fullScreen() && !accent) {
            // Buttons that lie right on the picture need a darker pane to stay readable.
            Ui.glass(context, x, y, w, 20, 7, hover ? 0x60FFFFFF : 0x70101420);
            Ui.centered(context, label, (int) (x + w / 2), (int) y + 6, 0xFFFFFFFF);
            hit(x, y, w, 20, action);
            return;
        }
        int color = accent ? hover ? Ui.mix(Ui.accent(), Ui.text(), 0.2f) : Ui.accent() : hover ? Ui.cardHover() : Ui.card();
        Ui.round(context, x, y, w, 20, 7, color);
        Ui.centered(context, label, (int) (x + w / 2), (int) y + 6, accent ? Ui.onAccent() : Ui.text());
        hit(x, y, w, 20, action);
    }

    protected String value(String key) {
        return fields.getOrDefault(key, "");
    }

    protected void set(String key, String value) {
        fields.put(key, value);
    }

    protected void field(DrawContext context, String key, String placeholder, float x, float y, float w) {
        Ui.round(context, x, y, w, 20, 7, key.equals(focus) ? Ui.cardHover() : Ui.card());
        String value = value(key);
        String shown = value;
        while (Ui.width(shown) > w - 20) shown = shown.substring(1);
        if (key.equals(focus) && System.currentTimeMillis() / 500 % 2 == 0) shown += "_";
        boolean empty = value.isEmpty() && !key.equals(focus);
        Ui.text(context, empty ? placeholder : shown, (int) x + 8, (int) y + 6, empty ? Ui.dim() : Ui.text());
        hit(x, y, w, 20, () -> focus = key);
    }

    protected static String cut(String value, int width) {
        if (Ui.width(value) <= width) return value;
        while (value.length() > 1 && Ui.width(value + "...") > width) value = value.substring(0, value.length() - 1);
        return value + "...";
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (leftAt != 0) return true;
        float scale = fit();
        float x = (float) (click.x() - left()) / scale;
        float y = (float) (click.y() - top()) / scale;
        focus = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (x >= hit.x && x < hit.x + hit.w && y >= hit.y && y < hit.y + hit.h) {
                hit.action.run();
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
        if (focus != null) {
            String value = value(focus);
            boolean control = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
                    || InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_SUPER);
            if (code == GLFW.GLFW_KEY_ENTER || code == GLFW.GLFW_KEY_ESCAPE) focus = null;
            else if (code == GLFW.GLFW_KEY_BACKSPACE && !value.isEmpty()) set(focus, value.substring(0, value.length() - 1));
            else if (code == GLFW.GLFW_KEY_V && control) {
                String pasted = value + client.keyboard.getClipboard().replaceAll("\\p{Cntrl}", "").trim();
                set(focus, pasted.substring(0, Math.min(100, pasted.length())));
            }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (focus != null && input.isValidChar() && value(focus).length() < 100) set(focus, value(focus) + input.asString());
        return true;
    }
}
