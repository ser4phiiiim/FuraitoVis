package dev.neko;

import dev.neko.mixin.BossBarAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Our own scoreboard and bossbar: they can be moved and resized like the rest of the HUD. */
final class SidePanels {
    private record Row(Text name, Text score) {}

    static void scoreboard(DrawContext context, boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        var font = client.textRenderer;
        Scoreboard board = client.world.getScoreboard();
        ScoreboardObjective objective = board.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        Text title;
        List<Row> rows = new ArrayList<>();
        if (objective != null) {
            title = objective.getDisplayName();
            var format = objective.getNumberFormatOr(StyledNumberFormat.RED);
            board.getScoreboardEntries(objective).stream()
                    .filter(entry -> !entry.hidden())
                    .sorted(Comparator.comparingInt(ScoreboardEntry::value).reversed()
                            .thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER))
                    .limit(15)
                    .forEach(entry -> rows.add(new Row(Team.decorateName(board.getScoreHolderTeam(entry.owner()), entry.name()),
                            entry.formatted(format))));
        } else if (editing) {
            title = Text.literal("Scoreboard");
            rows.add(new Row(Text.literal("Пример строки"), Text.literal("1")));
        } else return;

        int w = font.getWidth(title) + 16;
        for (Row row : rows) w = Math.max(w, font.getWidth(row.name) + font.getWidth(row.score) + 22);
        int h = 20 + rows.size() * 10;
        Hud.Element e = Hud.Element.SCOREBOARD;
        float scale = e.scale();
        int sw = Math.round(w * scale), sh = Math.round(h * scale);
        Hud.place(e, context, sw, sh, context.getScaledWindowWidth() - sw - 4, (context.getScaledWindowHeight() - sh) / 2);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(e.x, e.y);
        context.getMatrices().scale(scale, scale);
        Ui.round(context, 0, 0, w, h, 7, Hud.back());
        context.fill(8, 14, w - 8, 15, Config.accent());
        context.drawText(font, title, (w - font.getWidth(title)) / 2, 4, 0xFFFFFFFF, false);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            context.drawText(font, row.name, 7, 18 + i * 10, 0xFFFFFFFF, false);
            context.drawText(font, row.score, w - 7 - font.getWidth(row.score), 18 + i * 10, 0xFFFFFFFF, false);
        }
        context.getMatrices().popMatrix();
    }

    static void bossbar(DrawContext context, boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        var font = client.textRenderer;
        List<ClientBossBar> bars = new ArrayList<>(((BossBarAccessor) client.inGameHud.getBossBarHud()).neko$bars().values());
        if (bars.isEmpty() && !editing) return;
        int count = Math.max(1, Math.min(bars.size(), 4));
        int w = 190, h = count * 22;
        Hud.Element e = Hud.Element.BOSSBAR;
        float scale = e.scale();
        int sw = Math.round(w * scale), sh = Math.round(h * scale);
        Hud.place(e, context, sw, sh, (context.getScaledWindowWidth() - sw) / 2, 28);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(e.x, e.y);
        context.getMatrices().scale(scale, scale);
        for (int i = 0; i < count; i++) {
            ClientBossBar bar = bars.isEmpty() ? null : bars.get(i);
            Text name = bar == null ? Text.literal("Bossbar") : bar.getName();
            float part = bar == null ? 0.65f : bar.getPercent();
            int color = bar == null ? Config.accent() : switch (bar.getColor()) {
                case PINK -> 0xFFFF7FB0;
                case BLUE -> 0xFF8AB4FF;
                case RED -> 0xFFFF5C66;
                case GREEN -> 0xFF6FE3A0;
                case YELLOW -> 0xFFFFE36E;
                case PURPLE -> 0xFFA77BFF;
                case WHITE -> 0xFFF4F7FB;
            };
            int y = i * 22;
            Ui.round(context, 0, y, w, 20, 7, Hud.back());
            context.drawText(font, name, (w - font.getWidth(name)) / 2, y + 3, 0xFFFFFFFF, false);
            Ui.round(context, 8, y + 14, w - 16, 3, 1.5f, 0x40FFFFFF);
            if (part > 0) Ui.round(context, 8, y + 14, Math.max(3, (w - 16) * part), 3, 1.5f, color);
        }
        context.getMatrices().popMatrix();
    }
}
