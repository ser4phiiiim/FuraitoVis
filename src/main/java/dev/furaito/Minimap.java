package dev.furaito;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** A map of 16 blocks around the player, north up, with the creatures on it. */
public final class Minimap {
    private static final int RADIUS = 16;
    private static final int CELLS = RADIUS * 2 + 3;
    private static final int[][] COLORS = new int[CELLS][CELLS];
    private static int centerX;
    private static int centerZ;
    private static int ticks;

    public static void tick(MinecraftClient client) {
        if (!Module.MINIMAP.enabled || Module.MINIMAP.setting(0) == 0 || client.world == null || client.player == null) return;
        if (ticks++ % 8 != 0) return;
        centerX = client.player.getBlockX();
        centerZ = client.player.getBlockZ();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < CELLS; i++) {
            int north = Integer.MIN_VALUE;
            for (int j = 0; j < CELLS; j++) {
                int x = centerX + i - RADIUS - 1;
                int z = centerZ + j - RADIUS - 1;
                int y = client.world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                // In a cave or under a roof the surface says nothing: look down from the player's head.
                int head = client.player.getBlockY() + 2;
                if (y > head + 6) {
                    pos.set(x, head, z);
                    while (pos.getY() > head - 12 && client.world.getBlockState(pos).isAir()) pos.move(0, -1, 0);
                    y = pos.getY();
                }
                pos.set(x, y, z);
                BlockState state = client.world.getBlockState(pos);
                int rgb = state.getMapColor(client.world, pos).color;
                // Higher than the neighbour to the north is lighter, lower is darker.
                float light = north == Integer.MIN_VALUE || y == north ? 0.8f : y > north ? 0.98f : 0.62f;
                north = y;
                COLORS[i][j] = rgb == 0 ? 0 : 0xFF000000 | (int) ((rgb >> 16 & 255) * light) << 16
                        | (int) ((rgb >> 8 & 255) * light) << 8 | (int) ((rgb & 255) * light);
            }
        }
    }

    static void draw(DrawContext context, MinecraftClient client, int x, int y, int size) {
        float scale = size / (RADIUS * 2f);
        float tick = client.getRenderTickCounter().getTickProgress(false);
        var me = client.player.getLerpedPos(tick);
        context.enableScissor(x, y, x + size, y + size);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x + size / 2f, y + size / 2f);
        context.getMatrices().scale(scale, scale);
        if (Module.MINIMAP.setting(0) == 1) {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate((float) (centerX - me.x) - RADIUS - 1, (float) (centerZ - me.z) - RADIUS - 1);
            for (int i = 0; i < CELLS; i++) {
                for (int j = 0; j < CELLS; j++) {
                    if (COLORS[i][j] != 0) context.fill(i, j, i + 1, j + 1, COLORS[i][j]);
                }
            }
            context.getMatrices().popMatrix();
        }
        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || entity.isInvisible()) continue;
            var at = entity.getLerpedPos(tick);
            double dx = at.x - me.x;
            double dz = at.z - me.z;
            if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
            int color;
            if (entity instanceof PlayerEntity) color = 0xFFFFFFFF;
            else if (entity instanceof Monster) color = 0xFFFF4D57;
            else if (entity instanceof LivingEntity) color = 0xFF62E07A;
            else if (entity instanceof ItemEntity) color = 0xFFFFD54A;
            else continue;
            float r = entity instanceof PlayerEntity ? 1.5f : entity instanceof ItemEntity ? 0.7f : 1.1f;
            Ui.round(context, (float) dx - r - 0.4f, (float) dz - r - 0.4f, r * 2 + 0.8f, r * 2 + 0.8f, r + 0.4f, 0xC0000000);
            Ui.round(context, (float) dx - r, (float) dz - r, r * 2, r * 2, r, color);
        }
        context.getMatrices().popMatrix();
        // The player: an arrow that turns with the view.
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x + size / 2f, y + size / 2f);
        context.getMatrices().rotate((float) Math.toRadians(client.player.getYaw(tick) + 180));
        for (int i = 0; i < 7; i++) context.fill(-i / 2 - 1, i - 4, i / 2 + 1, i - 3, Config.accent());
        context.getMatrices().popMatrix();
        Ui.centered(context, "С", x + size / 2, y + 2, 0xFFFFFFFF);
        context.disableScissor();
    }
}
