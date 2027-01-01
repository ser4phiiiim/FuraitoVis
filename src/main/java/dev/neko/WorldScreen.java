package dev.neko;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldIcon;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.world.level.storage.LevelSummary;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** The single player worlds as cards, with the chosen one described on the right. */
public class WorldScreen extends Page {
    private final Screen parent;
    private CompletableFuture<List<LevelSummary>> loading;
    private String chosen;
    private final Map<String, WorldIcon> icons = new HashMap<>();

    public WorldScreen(Screen parent) {
        super("Миры");
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (loading != null) return;
        try {
            loading = client.getLevelStorage().loadSummaries(client.getLevelStorage().getLevelList());
        } catch (Exception e) {
            loading = CompletableFuture.failedFuture(e);
        }
    }

    @Override
    protected boolean fullScreen() {
        return true;
    }

    @Override
    protected void draw(DrawContext context) {
        topbar(context, 1, parent);
        field(context, "search", "Поиск мира", 16, 46, 190);
        button(context, "+ Создать мир", 212, 46, 100, true, () -> CreateWorldScreen.show(client, () -> client.setScreen(new WorldScreen(parent))));
        button(context, "Обычный список", 318, 46, 110, false, () -> client.setScreen(new SelectWorldScreen(this)));

        boolean ready = loading.isDone() && !loading.isCompletedExceptionally();
        if (!ready) {
            Ui.centered(context, loading.isDone() ? "Не получилось прочитать миры" : "Загружаю...", (int) (vw / 2), (int) (vh / 2), 0xFFFFFFFF);
            return;
        }
        String query = value("search").toLowerCase(Locale.ROOT);
        List<LevelSummary> worlds = loading.join().stream().sorted()
                .filter(w -> w.getDisplayName().toLowerCase(Locale.ROOT).contains(query)).toList();
        LevelSummary selected = worlds.stream().filter(w -> w.getName().equals(chosen)).findFirst()
                .orElse(worlds.isEmpty() ? null : worlds.get(0));

        float side = 180;
        float room = vw - side - 40;
        int columns = Math.max(1, (int) ((room + 8) / 158));
        float cw = (room - (columns - 1) * 8) / columns;
        float top = 76, bottom = vh - 10;
        maxScroll = Math.max(0, ((worlds.size() + columns - 1) / columns) * 66 - (bottom - top));
        float offset = animate("scroll", scroll);
        context.enableScissor(0, (int) top - 4, (int) vw, (int) bottom);
        for (int i = 0; i < worlds.size(); i++) {
            LevelSummary world = worlds.get(i);
            float x = 16 + (i % columns) * (cw + 8);
            float y = top + (i / columns) * 66 - offset;
            if (y + 58 < top || y > bottom) continue;
            float p = appear(Math.min(i, 12) * 40);
            boolean hover = over(x, y, cw, 58) && over(0, top, vw, bottom - top);
            float glow = animate("world" + i, hover ? 1 : 0);
            y += (1 - p) * 18 - glow * 2;
            if (world == selected) Ui.round(context, x - 1.5f, y - 1.5f, cw + 3, 61, 11, Ui.accent());
            Ui.glass(context, x, y, cw, 58, 10, Ui.fade(Ui.mix(0x80101420, 0x60FFFFFF, glow), p));
            icon(context, world, (int) x + 8, (int) y + 9, 40);
            Ui.text(context, cut(world.getDisplayName(), (int) cw - 62), (int) x + 55, (int) y + 14, 0xFFFFFFFF);
            Ui.text(context, cut(mode(world), (int) cw - 62), (int) x + 55, (int) y + 28, 0xA0FFFFFF);
            Ui.text(context, date(world), (int) x + 55, (int) y + 40, 0x70FFFFFF);
            if (hover) hit(x, y, cw, 58, () -> {
                // The second click on the chosen world opens it.
                if (world == selected) play(world);
                else chosen = world.getName();
            });
        }
        context.disableScissor();

        float sx = vw - side - 12 + (1 - appear(120)) * 40;
        Ui.glass(context, sx, 46, side, vh - 58, 12, 0x70101420);
        if (selected == null) {
            Ui.centered(context, "Миров пока нет", (int) (sx + side / 2), 90, 0xFFFFFFFF);
            return;
        }
        icon(context, selected, (int) (sx + side / 2) - 32, 60, 64);
        Ui.centered(context, cut(selected.getDisplayName(), (int) side - 16), (int) (sx + side / 2), 132, 0xFFFFFFFF);
        String[][] rows = {{"Режим", mode(selected)}, {"Играл", date(selected)}, {"Версия", selected.getVersion().getString()},
                {"Читы", selected.hasCheats() ? "Да" : "Нет"}};
        for (int i = 0; i < rows.length; i++) {
            Ui.text(context, rows[i][0], (int) sx + 12, 152 + i * 14, 0x90FFFFFF);
            String value = cut(rows[i][1], 100);
            Ui.text(context, value, (int) (sx + side - 12 - Ui.width(value)), 152 + i * 14, 0xFFFFFFFF);
        }
        button(context, "Играть", sx + 10, vh - 64, side - 20, true, () -> play(selected));
        button(context, "Изменить и удалить", sx + 10, vh - 40, side - 20, false, () -> client.setScreen(new SelectWorldScreen(this)));
    }

    private void play(LevelSummary world) {
        // Old or broken worlds go through the game's own screen with its warnings.
        if (!world.isImmediatelyLoadable()) client.setScreen(new SelectWorldScreen(this));
        else client.createIntegratedServerLoader().start(world.getName(), () -> client.setScreen(new WorldScreen(parent)));
    }

    private static String mode(LevelSummary world) {
        if (world.isHardcore()) return "Хардкор";
        return switch (world.getGameMode()) {
            case CREATIVE -> "Креатив";
            case ADVENTURE -> "Приключение";
            case SPECTATOR -> "Наблюдатель";
            default -> "Выживание";
        };
    }

    private static String date(LevelSummary world) {
        return DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                .format(Instant.ofEpochMilli(world.getLastPlayed()).atZone(ZoneId.systemDefault()));
    }

    private void icon(DrawContext context, LevelSummary world, int x, int y, int size) {
        WorldIcon icon = icons.computeIfAbsent(world.getName(), name -> {
            if (world.getIconPath() == null || !Files.isRegularFile(world.getIconPath())) return null;
            WorldIcon made = WorldIcon.forWorld(client.getTextureManager(), name);
            try (InputStream in = Files.newInputStream(world.getIconPath())) {
                made.load(NativeImage.read(in));
                return made;
            } catch (IOException | RuntimeException e) {
                made.close();
                return null;
            }
        });
        if (icon != null) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, icon.getTextureId(), x, y, 0, 0, size, size, size, size, size, size, -1);
        } else {
            Ui.round(context, x, y, size, size, 8, 0x30FFFFFF);
            Ui.icon(context, "globe", x + size / 4, y + size / 4, size / 2, 0xFFFFFFFF);
        }
    }

    @Override
    public void removed() {
        icons.values().forEach(i -> { if (i != null) i.close(); });
        icons.clear();
    }

    @Override
    public void close() {
        leave(parent);
    }
}
