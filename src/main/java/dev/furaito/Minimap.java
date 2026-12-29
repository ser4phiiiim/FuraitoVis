package dev.furaito;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** A map around the player with creatures on it; holding the player list key shows their names. */
public final class Minimap {
    private static final int SIZE = 192;
    private static final int HALF = SIZE / 2;
    private static final int[] RADII = {24, 40, 64};
    private static final Identifier ID = Identifier.of("furaito", "minimap");
    private static NativeImageBackedTexture texture;
    private static int centerX, centerZ, ticks;

    public static void tick(MinecraftClient client) {
        if (!Module.MINIMAP.enabled || Module.MINIMAP.setting(0) == 0 || client.world == null || client.player == null) return;
        if (ticks++ % 10 != 0) return;
        if (texture == null) {
            texture = new NativeImageBackedTexture(() -> "neko minimap", new NativeImage(SIZE, SIZE, true));
            client.getTextureManager().registerTexture(ID, texture);
        }
        NativeImage image = texture.getImage();
        centerX = client.player.getBlockX();
        centerZ = client.player.getBlockZ();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int head = client.player.getBlockY() + 2;
        for (int i = 0; i < SIZE; i++) {
            int north = Integer.MIN_VALUE;
            for (int j = 0; j < SIZE; j++) {
                int x = centerX + i - HALF;
                int z = centerZ + j - HALF;
                int y = client.world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                // Under a roof the surface says nothing: look down from the player's head.
                if (y > head + 6 && !client.world.isSkyVisible(client.player.getBlockPos().up())) {
                    pos.set(x, head, z);
                    while (pos.getY() > head - 14 && client.world.getBlockState(pos).isAir()) pos.move(0, -1, 0);
                    y = pos.getY();
                }
                pos.set(x, y, z);
                BlockState state = client.world.getBlockState(pos);
                int rgb = state.getMapColor(client.world, pos).color;
                float light = north == Integer.MIN_VALUE || y == north ? 0.86f
                        : y > north ? Math.min(1.15f, 0.96f + (y - north) * 0.05f) : Math.max(0.5f, 0.74f - (north - y) * 0.05f);
                north = y;
                if (!state.getFluidState().isEmpty()) {
                    int depth = 1;
                    BlockPos.Mutable below = pos.mutableCopy();
                    while (depth < 10 && !client.world.getBlockState(below.move(0, -1, 0)).getFluidState().isEmpty()) depth++;
                    light = 1.05f - depth * 0.055f;
                } else if (((x + z) & 1) == 0) {
                    light *= 0.96f;
                }
                image.setColorArgb(i, j, rgb == 0 ? 0 : 0xFF000000 | Math.min(255, (int) ((rgb >> 16 & 255) * light)) << 16
                        | Math.min(255, (int) ((rgb >> 8 & 255) * light)) << 8 | Math.min(255, (int) ((rgb & 255) * light)));
            }
        }
        texture.upload();
    }

    static void draw(DrawContext context, MinecraftClient client, int x, int y, int size) {
        int radius = RADII[Module.MINIMAP.setting(2)];
        float scale = size / (radius * 2f);
        float tick = client.getRenderTickCounter().getTickProgress(false);
        var me = client.player.getLerpedPos(tick);
        boolean turning = Module.MINIMAP.setting(3) == 1;
        float turn = turning ? (float) Math.toRadians(180 - client.player.getYaw(tick)) : 0;
        float cx = x + size / 2f, cy = y + size / 2f;
        context.enableScissor(x, y, x + size, y + size);
        if (texture != null && Module.MINIMAP.setting(0) == 1) {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(cx, cy);
            context.getMatrices().rotate(turn);
            context.getMatrices().scale(scale, scale);
            context.getMatrices().translate((float) (centerX - me.x) - HALF, (float) (centerZ - me.z) - HALF);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, ID, 0, 0, 0, 0, SIZE, SIZE, SIZE, SIZE, SIZE, SIZE, -1);
            context.getMatrices().popMatrix();
        }
        boolean names = client.options.playerListKey.isPressed();
        double cos = Math.cos(turn), sin = Math.sin(turn);
        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || entity.isInvisible()) continue;
            var at = entity.getLerpedPos(tick);
            double wx = (at.x - me.x) * scale;
            double wz = (at.z - me.z) * scale;
            float px = cx + (float) (wx * cos - wz * sin);
            float py = cy + (float) (wx * sin + wz * cos);
            if (px < x || py < y || px > x + size || py > y + size) continue;
            int color;
            if (entity instanceof PlayerEntity) color = 0xFFFFFFFF;
            else if (entity instanceof Monster) color = 0xFFFF4D57;
            else if (entity instanceof LivingEntity) color = 0xFF62E07A;
            else if (entity instanceof ItemEntity) color = 0xFFFFD54A;
            else continue;
            float r = entity instanceof PlayerEntity ? 2.2f : entity instanceof ItemEntity ? 1f : 1.6f;
            Ui.round(context, px - r - 0.6f, py - r - 0.6f, r * 2 + 1.2f, r * 2 + 1.2f, r + 0.6f, 0xD0000000);
            Ui.round(context, px - r, py - r, r * 2, r * 2, r, color);
            if (names) {
                String name = entity instanceof ItemEntity item ? item.getStack().getName().getString()
                        : entity.getName().getString();
                context.getMatrices().pushMatrix();
                context.getMatrices().translate(px, py + r + 1);
                context.getMatrices().scale(0.6f, 0.6f);
                int w = Ui.width(name);
                context.fill(-w / 2 - 2, -1, w / 2 + 2, 9, 0xB0000000);
                Ui.centered(context, name, 0, 0, color);
                context.getMatrices().popMatrix();
            }
        }
        // The player: an arrow that shows the view.
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(cx, cy);
        if (!turning) context.getMatrices().rotate((float) Math.toRadians(client.player.getYaw(tick) + 180));
        for (int i = 0; i < 8; i++) context.fill(-i / 2 - 1, i - 4, i / 2 + 1, i - 3, Config.accent());
        context.getMatrices().popMatrix();
        Ui.centered(context, "С", (int) (cx + Math.sin(turn) * (size / 2f - 7)), (int) (cy - Math.cos(turn) * (size / 2f - 7)) - 4, 0xFFFFFFFF);
        context.disableScissor();
        Ui.centered(context, client.player.getBlockX() + ", " + client.player.getBlockY() + ", " + client.player.getBlockZ(),
                x + size / 2, y + size + 6, 0xFFFFFFFF);
    }
}
