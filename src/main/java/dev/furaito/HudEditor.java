package dev.furaito;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Lets the player drag the HUD elements with the mouse. */
public class HudEditor extends Screen {
    private Hud.Element dragged;
    private int grabX;
    private int grabY;

    public HudEditor() {
        super(Text.literal("HUD Furaito"));
    }

    /** No blur here: the game and the HUD have to stay sharp. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x50000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        // Guides through the middle of the screen.
        context.fill(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        context.fill(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);

        if (dragged != null && dragged.w > 0) {
            int x = snap(mouseX - grabX, dragged.w, width);
            int y = snap(mouseY - grabY, dragged.h, height);
            dragged.move(x, y, width, height);
        }
        Hud.draw(context, true);
        for (Hud.Element e : Hud.Element.values()) {
            if (e == dragged || dragged == null && e.contains(mouseX, mouseY)) outline(context, e);
        }

        String hint = "Тяни мышкой. ПКМ вернуть на место, Esc назад. Выключенные модули тут не видны";
        int w = Ui.width(hint);
        Ui.round(context, width / 2f - w / 2f - 10, 34, w + 20, 17, 8, Ui.window());
        Ui.centered(context, hint, width / 2, 38, Ui.text());
    }

    /** Sticks to the edges and the middle of the screen when close to them. */
    private static int snap(int position, int size, int screen) {
        for (int target : new int[]{6, (screen - size) / 2, screen - size - 6}) {
            if (Math.abs(position - target) < 5) return target;
        }
        return position;
    }

    private static void outline(DrawContext context, Hud.Element e) {
        int color = Config.accent();
        context.fill(e.x - 2, e.y - 2, e.x + e.w + 2, e.y - 1, color);
        context.fill(e.x - 2, e.y + e.h + 1, e.x + e.w + 2, e.y + e.h + 2, color);
        context.fill(e.x - 2, e.y - 1, e.x - 1, e.y + e.h + 1, color);
        context.fill(e.x + e.w + 1, e.y - 1, e.x + e.w + 2, e.y + e.h + 1, color);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Hud.Element[] elements = Hud.Element.values();
        for (int i = elements.length - 1; i >= 0; i--) {
            Hud.Element e = elements[i];
            if (!e.contains(click.x(), click.y())) continue;
            if (click.button() == 1) e.reset();
            else if (click.button() == 0) {
                dragged = e;
                grabX = (int) click.x() - e.x;
                grabY = (int) click.y() - e.y;
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragged = null;
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        client.setScreen(new ClickGui());
        Extras.menu(true);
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
