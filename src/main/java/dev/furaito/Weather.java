package dev.furaito;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Rain with puddles and snow with a cover on the ground, seen only by this player. */
public final class Weather {
    private static final int RADIUS = 14;
    private static final Random RANDOM = new Random();
    private static final List<BlockPos> GROUND = new ArrayList<>();
    /** From 0 to 1: how much has gathered on the ground. */
    private static float cover;
    private static int kind;
    private static int ticks;
    private static float rainBefore = -1;

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            GROUND.clear();
            rainBefore = -1;
            kind = 0;
            return;
        }
        if (client.isPaused()) return;
        int wanted = Module.ATMOSPHERE.enabled ? Module.ATMOSPHERE.setting(2) : 0;
        if (wanted != kind) {
            kind = wanted;
            cover = 0;
            ticks = 0;
        }
        if (kind == 1) {
            if (rainBefore < 0) rainBefore = client.world.getRainGradient(1);
            client.world.setRainGradient(1);
        } else if (rainBefore >= 0) {
            client.world.setRainGradient(rainBefore);
            rainBefore = -1;
        }
        if (kind == 0) {
            GROUND.clear();
            return;
        }
        cover = Math.min(1, cover + 1 / 300f);
        if (kind == 2) {
            Vec3d at = client.player.getEyePos();
            for (int i = 0; i < 14; i++) {
                double x = at.x + RANDOM.nextDouble() * 24 - 12;
                double z = at.z + RANDOM.nextDouble() * 24 - 12;
                double y = at.y + 2 + RANDOM.nextDouble() * 7;
                // Nothing falls under a roof.
                if (y < client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z))) continue;
                client.world.addParticleClient(ParticleTypes.SNOWFLAKE, x, y, z, 0.01, -0.09, 0.01);
            }
        }
        if (ticks++ % 20 != 0) return;
        GROUND.clear();
        int px = client.player.getBlockX();
        int pz = client.player.getBlockZ();
        for (int x = px - RADIUS; x <= px + RADIUS; x++) {
            for (int z = pz - RADIUS; z <= pz + RADIUS; z++) {
                int y = client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                if (Math.abs(y - client.player.getBlockY()) > 14) continue;
                BlockPos below = new BlockPos(x, y - 1, z);
                BlockState state = client.world.getBlockState(below);
                if (state.getFluidState().isEmpty() && state.isSideSolidFullSquare(client.world, below, Direction.UP)) {
                    GROUND.add(below);
                }
            }
        }
    }

    /** The same number for the same block every time, from 0 to 1. */
    private static float chance(BlockPos pos, int salt) {
        long n = pos.getX() * 73428767L ^ pos.getZ() * 912931L ^ salt * 19349663L;
        n ^= n >>> 13;
        return (n * 1274126177L >>> 16 & 1023) / 1023f;
    }

    public static void render(WorldRenderContext context) {
        if (kind == 0 || GROUND.isEmpty()) return;
        Vec3d camera = context.worldState().cameraRenderState.pos;
        MatrixStack.Entry entry = context.matrices().peek();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        for (BlockPos pos : GROUND) {
            float x = (float) (pos.getX() - camera.x);
            float y = (float) (pos.getY() + 1 - camera.y);
            float z = (float) (pos.getZ() - camera.z);
            if (kind == 2) {
                // Blocks get their snow one after another, the layer then thickens.
                float own = Math.min(1, (cover - chance(pos, 1) * 0.6f) / 0.4f);
                if (own <= 0) continue;
                int shade = 236 + (int) (chance(pos, 2) * 16);
                int color = (int) (235 * own) << 24 | shade << 16 | shade << 8 | 255;
                quad(buffer, entry, x, y + 0.012f + 0.03f * own, z, x + 1, z + 1, color);
            } else if (chance(pos, 3) > 0.82f) {
                float r = (0.22f + 0.27f * chance(pos, 4)) * cover;
                float cx = x + 0.5f;
                float cz = z + 0.5f;
                // A rounded puddle out of three strips.
                quad(buffer, entry, cx - r, y + 0.012f, cz - r * 0.5f, cx + r, cz + r * 0.5f, 0x78385A86);
                quad(buffer, entry, cx - r * 0.7f, y + 0.012f, cz - r * 0.85f, cx + r * 0.7f, cz - r * 0.5f, 0x78385A86);
                quad(buffer, entry, cx - r * 0.7f, y + 0.012f, cz + r * 0.5f, cx + r * 0.7f, cz + r * 0.85f, 0x78385A86);
                // A glint of the sky that slowly wanders.
                float glint = (float) Math.sin(System.currentTimeMillis() / 700.0 + chance(pos, 5) * 6) * r * 0.4f;
                quad(buffer, entry, cx + glint - r * 0.2f, y + 0.014f, cz - r * 0.15f, cx + glint + r * 0.2f, cz - r * 0.06f, 0x60CFE4FF);
            }
        }
    }

    private static void quad(VertexConsumer buffer, MatrixStack.Entry entry, float x1, float y, float z1, float x2, float z2, int color) {
        buffer.vertex(entry, x1, y, z1).color(color);
        buffer.vertex(entry, x1, y, z2).color(color);
        buffer.vertex(entry, x2, y, z2).color(color);
        buffer.vertex(entry, x2, y, z1).color(color);
    }
}
