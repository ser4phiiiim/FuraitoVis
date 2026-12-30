package dev.neko;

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
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** A map around the player with creatures on it; holding the player list key shows their names. */
public final class Minimap {
    private static final int SIZE = 192;
    private static final int HALF = SIZE / 2;
    private static final int[] RADII = {24, 40, 64};
    private static final Identifier ID = Identifier.of("neko", "minimap");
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
                int rgb = tone(state, client.world.getBlockState(pos).getMapColor(client.world, pos).color, x, z);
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

    /** Calmer colours than the paper map of the game, and lava that looks like lava, not like red paint. */
    private static int tone(BlockState state, int rgb, int x, int z) {
        if (rgb == 0) return 0;
        int grain = (int) ((x * 73428767L ^ z * 912931L) >>> 7 & 7);
        if (state.getFluidState().isIn(FluidTags.LAVA)) return mix(0xC8561E, 0xF2A23A, grain / 7f);
        if (state.getFluidState().isIn(FluidTags.WATER)) return 0x2F5F8F;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int grey = (r * 30 + g * 59 + b * 11) / 100;
        return mix(mix(rgb, grey * 0x010101, 0.22f), 0x1A2230, 0.08f);
    }

    private static int mix(int from, int to, float part) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            out |= (int) (a + (b - a) * part) << shift;
        }
        return out;
    }

    static void draw(DrawContext context, MinecraftClient client, int x, int y, int size) {
        int radius = RADII[Module.MINIMAP.setting(2)];
        float scale = size / (radius * 2f);
        float tick = client.getRenderTickCounter().getTickProgress(false);
        var me = client.player.getLerpedPos(tick);
        boolean turning = Module.MINIMAP.setting(3) == 1;
        float turn = turning ? (float) Math.toRadians(180 - client.player.getYaw(tick)) : 0;
        float cx = x + size / 2f, cy = y + size / 2f;
        // A soft shadow, a dark body and a thin light rim around the map.
        for (int i = 4; i > 0; i--) Ui.round(context, x - 4 - i, y - 4 - i + 2, size + 8 + i * 2, size + 8 + i * 2, 12 + i, 0x14000000);
        Ui.round(context, x - 4, y - 4, size + 8, size + 8, 12, 0x66FFFFFF);
        Ui.round(context, x - 3, y - 3, size + 6, size + 6, 11, 0xF20C0E13);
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
            // The rim keeps the colour: white player, red monster, green animal.
            if (Module.MINIMAP.setting(4) == 0 && Heads.draw(context, client, entity, px, py,
                    entity instanceof PlayerEntity ? 8 : 7, color)) {
                r = 4;
            } else {
                Ui.round(context, px - r - 0.6f, py - r - 0.6f, r * 2 + 1.2f, r * 2 + 1.2f, r + 0.6f, 0xD0000000);
                Ui.round(context, px - r, py - r, r * 2, r * 2, r, color);
            }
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
        // Edges fade into the frame.
        for (int i = 0; i < 9; i++) {
            int shade = (90 - i * 10) << 24 | 0x0C0E13;
            context.fill(x + i, y + i, x + size - i, y + i + 1, shade);
            context.fill(x + i, y + size - i - 1, x + size - i, y + size - i, shade);
            context.fill(x + i, y + i + 1, x + i + 1, y + size - i - 1, shade);
            context.fill(x + size - i - 1, y + i + 1, x + size - i, y + size - i - 1, shade);
        }
        context.disableScissor();
        String[] sides = {"С", "В", "Ю", "З"};
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2;
            double sx = Math.sin(a), sy = -Math.cos(a);
            // Slide the letter along the square edge in its direction.
            double reach = (size / 2.0 - 1) / Math.max(Math.abs(sx), Math.abs(sy));
            int lx = (int) (cx + sx * reach), ly = (int) (cy + sy * reach);
            Ui.round(context, lx - 6, ly - 6, 12, 12, 6, i == 0 ? Config.accent() : 0xF20C0E13);
            Ui.centered(context, sides[i], lx, ly - 4, i == 0 ? 0xFF0C0E13 : 0xFFC9CDD6);
        }
        String at = client.player.getBlockX() + "  " + client.player.getBlockY() + "  " + client.player.getBlockZ();
        int w = Ui.width(at) + 14;
        Ui.round(context, x + (size - w) / 2f, y + size + 8, w, 14, 7, 0xF20C0E13);
        Ui.centered(context, at, x + size / 2, y + size + 11, 0xFFE8EAF0);
    }
}
