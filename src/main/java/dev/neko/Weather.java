package dev.neko;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Rain with puddles and snow with a cover on the ground, seen only by this player. */
public final class Weather {
    private static final Random RANDOM = new Random();
    private static final List<BlockPos> GROUND = new ArrayList<>();
    /** From 0 to 1: how much has gathered on the ground. */
    private static float cover;
    private static int kind;
    private static int ticks;
    private static float rainBefore = -1;
    private static final int[] RADII = {12, 24, 40};

    private record Print(Vec3d at, float yaw, long time) {}
    private static final ArrayDeque<Print> PRINTS = new ArrayDeque<>();
    private static final long PRINT_LIFE = 9000;
    private static Vec3d lastStep;
    private static boolean left;

    /** Soft crunch and a mark for every step on the snow cover. */
    private static void steps(MinecraftClient client) {
        var player = client.player;
        Vec3d at = new Vec3d(player.getX(), player.getY(), player.getZ());
        if (cover < 0.25f || !player.isOnGround() || player.isTouchingWater()) return;
        if (lastStep != null && lastStep.squaredDistanceTo(at) < 0.75 * 0.75) return;
        lastStep = at;
        int x = player.getBlockX(), z = player.getBlockZ();
        // Under a roof or on an arena's edge there is no snow to step on.
        if (at.y + 0.6 < client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) || blocked(client.world, x, z)) return;
        left = !left;
        double yaw = Math.toRadians(player.getYaw());
        double side = left ? 0.14 : -0.14;
        PRINTS.add(new Print(at.add(Math.cos(yaw) * side, 0, Math.sin(yaw) * side), (float) yaw, System.currentTimeMillis()));
        while (PRINTS.size() > 80) PRINTS.removeFirst();
        client.world.playSoundClient(at.x, at.y, at.z, SoundEvents.BLOCK_SNOW_STEP, SoundCategory.PLAYERS,
                0.45f, 0.85f + RANDOM.nextFloat() * 0.3f, false);
    }

    private static int radius() {
        return RADII[Module.ATMOSPHERE.setting(3)];
    }

    /** The top of this column is bedrock or a barrier: the edge of an arena, nothing lands there. */
    static boolean blocked(World world, int x, int z) {
        BlockState state = world.getBlockState(new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1, z));
        return state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.BARRIER);
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            GROUND.clear();
            rainBefore = -1;
            kind = 0;
            return;
        }
        if (client.isPaused()) return;
        String before = Config.extra.getProperty("opt.weather");
        if (before != null && !(Module.ATMOSPHERE.enabled && Module.ATMOSPHERE.setting(2) == 1)) {
            client.options.getWeatherRadius().setValue(Integer.parseInt(before));
            Config.extra.remove("opt.weather");
        }
        int wanted = Module.ATMOSPHERE.enabled ? Module.ATMOSPHERE.setting(2) : 0;
        if (wanted != kind) {
            kind = wanted;
            cover = 0;
            ticks = 0;
        }
        if (kind == 1) {
            if (rainBefore < 0) rainBefore = client.world.getRainGradient(1);
            client.world.setRainGradient(1);
            // The game's own radius goes to its maximum while our rain is on.
            var option = client.options.getWeatherRadius();
            if (Config.extra.getProperty("opt.weather") == null) {
                Config.extra.setProperty("opt.weather", String.valueOf(option.getValue()));
                option.setValue(10);
            }
        } else if (rainBefore >= 0) {
            client.world.setRainGradient(rainBefore);
            rainBefore = -1;
        }
        if (kind == 0) {
            GROUND.clear();
            PRINTS.clear();
            return;
        }
        cover = Math.min(1, cover + 1 / 300f);
        if (kind == 2) steps(client);
        else PRINTS.clear();
        if (kind == 2) {
            Vec3d at = client.player.getEyePos();
            int r = radius();
            // More flakes for a wider circle, but not as many as its area asks for.
            for (int i = 0; i < Math.min(r + 4, 30); i++) {
                double x = at.x + (RANDOM.nextDouble() * 2 - 1) * r;
                double z = at.z + (RANDOM.nextDouble() * 2 - 1) * r;
                double y = at.y + 2 + RANDOM.nextDouble() * 7;
                int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
                // Nothing falls under a roof or over an arena's edge.
                if (y < client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz) || blocked(client.world, bx, bz)) continue;
                // "Important" particles stay visible far away and with particles turned down.
                client.world.addImportantParticleClient(ParticleTypes.SNOWFLAKE, x, y, z, 0.01, -0.09, 0.01);
            }
        }
        if (ticks++ % 40 != 0) return;
        GROUND.clear();
        int r = Math.min(radius(), 32);
        int px = client.player.getBlockX();
        int pz = client.player.getBlockZ();
        for (int x = px - r; x <= px + r; x++) {
            for (int z = pz - r; z <= pz + r; z++) {
                int y = client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                // Flying up keeps the cover: it only fades out far below.
                if (Math.abs(y - client.player.getBlockY()) > 96) continue;
                BlockPos below = new BlockPos(x, y - 1, z);
                BlockState state = client.world.getBlockState(below);
                if (!state.isOf(Blocks.BEDROCK) && !state.isOf(Blocks.BARRIER) && state.getFluidState().isEmpty() && state.isSideSolidFullSquare(client.world, below, Direction.UP)) {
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
        if (kind == 0 || GROUND.isEmpty() && PRINTS.isEmpty()) return;
        Vec3d camera = context.worldState().cameraRenderState.pos;
        MatrixStack.Entry entry = context.matrices().peek();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        if (kind == 1) rain(buffer, entry, camera);
        for (BlockPos pos : GROUND) {
            float x = (float) (pos.getX() - camera.x);
            float y = (float) (pos.getY() + 1 - camera.y);
            float z = (float) (pos.getZ() - camera.z);
            if (kind == 2) {
                // Blocks get their snow one after another, the layer then thickens.
                float own = Math.min(1, (cover - chance(pos, 1) * 0.6f) / 0.4f);
                // Melts away smoothly with the height above it.
                own *= (float) Math.max(0, Math.min(1, (96 - Math.abs(y)) / 56));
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
        long now = System.currentTimeMillis();
        PRINTS.removeIf(p -> now - p.time > PRINT_LIFE);
        for (Print p : PRINTS) {
            int alpha = (int) (150 * Math.min(1f, (PRINT_LIFE - (now - p.time)) / 3000f));
            float x = (float) (p.at.x - camera.x), y = (float) (p.at.y + 0.055 - camera.y), z = (float) (p.at.z - camera.z);
            float fx = (float) -Math.sin(p.yaw) * 0.14f, fz = (float) Math.cos(p.yaw) * 0.14f;
            float sx = fz * 0.55f, sz = -fx * 0.55f;
            int color = alpha << 24 | 0x8FA3BE;
            buffer.vertex(entry, x - fx - sx, y, z - fz - sz).color(color);
            buffer.vertex(entry, x + fx - sx, y, z + fz - sz).color(color);
            buffer.vertex(entry, x + fx + sx, y, z + fz + sz).color(color);
            buffer.vertex(entry, x - fx + sx, y, z - fz + sz).color(color);
        }
    }

    /** The game draws rain for 10 blocks at most; beyond that these drops take over. */
    private static void rain(VertexConsumer buffer, MatrixStack.Entry entry, Vec3d camera) {
        var world = MinecraftClient.getInstance().world;
        int r = Math.min(radius(), 28);
        double time = System.currentTimeMillis() % 100_000 / 1000.0;
        int px = (int) Math.floor(camera.x), pz = (int) Math.floor(camera.z);
        for (int x = px - r; x <= px + r; x++) {
            for (int z = pz - r; z <= pz + r; z++) {
                // One drop in every third column, outside of the game's own rain.
                if (Math.floorMod(x * 31 + z * 17, 3) != 0 || Math.max(Math.abs(x - px), Math.abs(z - pz)) < 9) continue;
                BlockPos column = new BlockPos(x, 0, z);
                double fall = (time * 14 + chance(column, 6) * 16) % 16;
                double y = camera.y + 10 - fall;
                if (y < world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) || blocked(world, x, z)) continue;
                float cx = (float) (x + chance(column, 7) - camera.x);
                float cz = (float) (z + chance(column, 8) - camera.z);
                float low = (float) (y - camera.y);
                // A thin streak turned towards the camera.
                float length = (float) Math.max(0.01, Math.hypot(cx, cz));
                float sx = -cz / length * 0.015f, sz = cx / length * 0.015f;
                buffer.vertex(entry, cx - sx, low, cz - sz).color(0x709DBBE8);
                buffer.vertex(entry, cx + sx, low, cz + sz).color(0x709DBBE8);
                buffer.vertex(entry, cx + sx, low + 0.9f, cz + sz).color(0x309DBBE8);
                buffer.vertex(entry, cx - sx, low + 0.9f, cz - sz).color(0x309DBBE8);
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
