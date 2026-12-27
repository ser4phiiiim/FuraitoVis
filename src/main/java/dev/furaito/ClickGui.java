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
    private static final int W = 360;
    private static final int H = 210;
    private static Module.Tab tab = Module.Tab.VISUALS;
    private TextFieldWidget search;

    public ClickGui() {
        super(Text.literal("Furaito Visuals"));
    }

    private int left() { return (width - W) / 2; }

    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, left() + W - 108, top() + 8, 98, 16, Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Поиск"));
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

        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int mx = x + 8 + (i % 2) * 174;
            int my = y + 40 + (i / 2) * 28;
            context.fill(mx, my, mx + 170, my + 24, m.enabled ? 0xFF1A2636 : 0xFF0D141E);
            context.drawTextWithShadow(textRenderer, m.title, mx + 8, my + 8, 0xFFEEF4FB);
            int sx = mx + 140;
            context.fill(sx, my + 7, sx + 22, my + 17, m.enabled ? accent : 0xFF2A3A4F);
            int knob = m.enabled ? sx + 13 : sx + 1;
            context.fill(knob, my + 8, knob + 8, my + 16, 0xFFFFFFFF);
        }

        context.drawTextWithShadow(textRenderer, "Цвет клиента", x + 12, y + H - 18, 0xFF8FA3BA);
        for (int i = 0; i < Config.COLORS.length; i++) {
            int cx = x + W - 100 + i * 18;
            if (i == Config.color) context.fill(cx - 2, y + H - 22, cx + 14, y + H - 6, 0xFFFFFFFF);
            context.fill(cx, y + H - 20, cx + 12, y + H - 8, 0xFF000000 | Config.COLORS[i]);
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        if (click.button() == 0) {
            int x = left();
            int y = top();
            int tx = x + 70;
            for (Module.Tab t : Module.Tab.values()) {
                int tw = textRenderer.getWidth(t.title) + 16;
                if (inside(mouseX, mouseY, tx, y + 8, tw, 16)) {
                    tab = t;
                    search.setText("");
                    return true;
                }
                tx += tw + 4;
            }
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mouseX, mouseY, x + 8 + (i % 2) * 174, y + 40 + (i / 2) * 28, 170, 24)) {
                    list.get(i).enabled = !list.get(i).enabled;
                    return true;
                }
            }
            for (int i = 0; i < Config.COLORS.length; i++) {
                if (inside(mouseX, mouseY, x + W - 100 + i * 18, y + H - 20, 12, 12)) {
                    Config.color = i;
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
