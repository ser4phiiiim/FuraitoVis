package dev.furaito;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** A carousel of menu pictures. */
public class BackgroundScreen extends Page {
    private final Screen parent;
    private int index;

    public BackgroundScreen(Screen parent) {
        super("Фон меню");
        this.parent = parent;
    }

    @Override
    protected boolean fullScreen() {
        return true;
    }

    @Override
    protected void init() {
        Backgrounds.rescan();
        index = Math.max(0, Backgrounds.list().indexOf(Backgrounds.selected()));
    }

    private void move(int direction) {
        index = Math.floorMod(index + direction, Backgrounds.list().size());
    }

    @Override
    protected void draw(DrawContext context) {
        List<Backgrounds.Entry> list = Backgrounds.list();
        float cx = vw / 2;
        float cy = vh / 2 - 10;
        Ui.centered(context, "Выбери атмосферу меню", (int) cx, (int) cy - 82, Ui.fade(0xFFFFFFFF, appear(0)));
        Ui.centered(context, "Листай стрелками или колесом мыши", (int) cx, (int) cy - 68, Ui.fade(0xB0FFFFFF, appear(60)));

        float position = animate("position", index);
        for (int i = 0; i < list.size(); i++) {
            float d = i - position;
            if (Math.abs(d) > 1.6f) continue;
            Backgrounds.Entry e = list.get(i);
            Backgrounds.load(e);
            float near = Math.max(0, 1 - Math.abs(d));
            float alpha = Math.min(1, 1.8f - Math.abs(d)) * appear(80);
            int w = Math.round(120 + 40 * near);
            int h = w * 9 / 16;
            int x = Math.round(cx + d * 160 - w / 2f);
            int y = Math.round(cy - h / 2f);
            if (near > 0.5f) Ui.glass(context, x - 5, y - 5, w + 10, h + 10, 11, Ui.fade(0x50FFFFFF, alpha * (near * 2 - 1)));
            if (e.thumb != null) {
                context.drawTexture(RenderPipelines.GUI_TEXTURED, e.thumb, x, y, 0, 0, w, h, w, h, w, h, Ui.fade(-1, alpha));
            } else {
                Ui.glass(context, x, y, w, h, 8, 0x60101420);
                Ui.centered(context, "...", x + w / 2, y + h / 2 - 4, 0xFFFFFFFF);
            }
            Ui.centered(context, cut(e.title, w), x + w / 2, y + h + 9, Ui.fade(0xFFFFFFFF, alpha * (0.5f + near / 2)));
            int target = i;
            hit(x, y, w, h, () -> {
                if (index == target) choose();
                else index = target;
            });
        }

        float dots = list.size() * 9;
        for (int i = 0; i < list.size(); i++) {
            float on = animate("dot" + i, i == index ? 1 : 0);
            Ui.round(context, cx - dots / 2 + i * 9 - on * 2, cy + 72, 4 + on * 4, 4, 2, Ui.mix(0x60FFFFFF, 0xFFFFFFFF, on));
        }
        button(context, "<", cx - 250, cy - 10, 22, false, () -> move(-1));
        button(context, ">", cx + 228, cy - 10, 22, false, () -> move(1));
        button(context, "Назад", cx - 150, cy + 90, 80, false, () -> client.setScreen(parent));
        button(context, "Открыть папку", cx - 62, cy + 90, 124, false,
                () -> Util.getOperatingSystem().open(Backgrounds.folder().toFile()));
        button(context, "Выбрать", cx + 70, cy + 90, 80, true, this::choose);
    }

    private void choose() {
        Backgrounds.select(Backgrounds.list().get(index));
        client.setScreen(parent);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        move(vertical > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_LEFT) move(-1);
        else if (input.key() == GLFW.GLFW_KEY_RIGHT) move(1);
        else if (input.key() == GLFW.GLFW_KEY_ENTER) choose();
        else return super.keyPressed(input);
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
