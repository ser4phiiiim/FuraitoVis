package dev.furaito;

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
    private Runnable leaving;
    private long leaveStart;

    /** Plays the closing animation and only then does the action. */
    protected void leave(Runnable action) {
        if (Ui.option("animations", 0, 2) == 1) action.run();
        else if (leaving == null) {
            leaving = action;
            leaveStart = System.currentTimeMillis();
        }
    }

    @Override
    public void close() {
        leave(() -> super.close());
    }

    protected Page(String title) {
        super(Text.literal(title));
    }

    /** Draws the content; the window starts at (0, 0). */
    protected abstract void draw(DrawContext context);

    private float fit() {
        return Math.min(1.15f, Math.min((width - 8f) / W, (height - 8f) / H));
    }

    @Override
    protected void init() {
        leaving = null;
    }

    @Override
    public void render(DrawContext context, int rawX, int rawY, float delta) {
        // Our own background: a plain color with two soft spots of the client color.
        context.fill(0, 0, width, height, 0xFF000000 | Ui.window());
        int glow = Config.accent() & 0xFFFFFF;
        for (int i = 0; i < 6; i++) {
            int r = 160 - i * 22;
            Ui.round(context, width * 0.12f - r, height * 0.15f - r, r * 2, r * 2, r, 0x07000000 | glow);
            Ui.round(context, width * 0.9f - r, height * 0.9f - r, r * 2, r * 2, r, 0x07000000 | glow);
        }
        super.render(context, rawX, rawY, delta);
        float left0 = leaving == null ? 1 : Math.max(0.1f, 1 - (System.currentTimeMillis() - leaveStart) / 160f);
        float scale = fit() * left0;
        float left = (width - W * scale) / 2;
        float top = (height - H * scale) / 2;
        mouseX = (int) ((rawX - left) / scale);
        mouseY = (int) ((rawY - top) / scale);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        hits.clear();
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(left, top);
        context.getMatrices().scale(scale, scale);
        Ui.round(context, 0, 0, W, H, 12, 0xFF000000 | Ui.window());
        draw(context);
        context.getMatrices().popMatrix();
        if (leaving != null && left0 <= 0.1f) {
            Runnable action = leaving;
            leaving = null;
            action.run();
        }
    }

    protected boolean over(float x, float y, float w, float h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    protected void hit(float x, float y, float w, float h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    protected void header(DrawContext context, String title, Screen back) {
        Ui.icon(context, "plane", 12, 11, 13, Ui.accent());
        Ui.text(context, title, 31, 14, Ui.text());
        button(context, "Назад", W - 58, 7, 50, false, () -> leave(() -> client.setScreen(back)));
    }

    protected void button(DrawContext context, String label, float x, float y, float w, boolean accent, Runnable action) {
        boolean hover = over(x, y, w, 20);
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
        float scale = fit();
        float x = (float) (click.x() - (width - W * scale) / 2) / scale;
        float y = (float) (click.y() - (height - H * scale) / 2) / scale;
        focus = null;
        if (leaving != null) return true;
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
