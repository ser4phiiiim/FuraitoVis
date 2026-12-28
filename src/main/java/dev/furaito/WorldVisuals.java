package dev.furaito;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Lines drawn in the world. They are depth tested, so nothing shows through walls. */
public final class WorldVisuals {
    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;
        if (!Module.HITBOXES.enabled && !Module.TARGET_ESP.enabled && Effects.RINGS.isEmpty() && Sparks.empty()) return;

        Vec3d camera = context.worldState().cameraRenderState.pos;
        float tick = client.getRenderTickCounter().getTickProgress(false);
        MatrixStack.Entry entry = context.matrices().peek();
        VertexConsumer lines = context.consumers().getBuffer(RenderLayers.lines());

        if (Module.HITBOXES.enabled) {
            float width = 1.5f + Module.HITBOXES.setting(1) * 1.5f;
            boolean playersOnly = Module.HITBOXES.setting(2) == 1;
            for (Entity entity : client.world.getEntities()) {
                if (!(entity instanceof LivingEntity) || entity instanceof Pets.Pet || entity.isInvisible()) continue;
                if (playersOnly && !(entity instanceof PlayerEntity)) continue;
                if (entity == client.player && client.options.getPerspective().isFirstPerson()) continue;
                if (entity.squaredDistanceTo(client.player) > 32 * 32) continue;
                Box box = boxOf(entity, tick).offset(-camera.x, -camera.y, -camera.z);
                if (Module.HITBOXES.setting(0) == 0) frame(lines, entry, box, 1.0, Config.accent(), width);
                else frame(lines, entry, box, 0.25, Config.accent(), width);
            }
        }

        if (Module.JUMP_CIRCLES.enabled) jumpCircles(lines, entry, camera);

        LivingEntity target = Effects.target(client);
        if (Module.TARGET_ESP.enabled && target != null && !target.isInvisible()) {
            Box box = boxOf(target, tick).offset(-camera.x, -camera.y, -camera.z);
            double speed = 0.0015 * (Module.TARGET_ESP.setting(1) + 1);
            double time = System.currentTimeMillis() % 1_000_000L * speed;
            Vec3d center = box.getCenter();
            double radius = (box.maxX - box.minX) * 0.75;
            double height = box.maxY - box.minY;
            int style = Module.TARGET_ESP.setting(0);
            if (style == 2) {
                double pulse = 0.1 + 0.08 * Math.sin(time * 2);
                frame(lines, entry, box.expand(pulse), 0.3, Config.accent(), 4f);
            } else {
                for (int i = 0; i <= style; i++) {
                    double y = box.minY + height * (0.5 + 0.5 * Math.sin(time + i * Math.PI));
                    ring(lines, entry, center.x, y, center.z, radius, Config.accent(), 4f);
                }
            }
        }

        // Quads go last: asking for another layer finishes the lines.
        if (!Sparks.empty()) {
            Sparks.render(context.consumers().getBuffer(RenderLayers.debugQuads()), entry, camera);
        }
    }

    private static void jumpCircles(VertexConsumer lines, MatrixStack.Entry entry, Vec3d camera) {
        double radius = new double[]{1.0, 1.7, 2.8}[Module.JUMP_CIRCLES.setting(0)];
        int count = 1 + Module.JUMP_CIRCLES.setting(1) * 2;
        long now = System.currentTimeMillis();
        for (Effects.Ring circle : Effects.RINGS) {
            Vec3d c = circle.center().subtract(camera);
            for (int i = 0; i < count; i++) {
                // Each next ring starts a bit later, grows and fades out.
                float age = (now - circle.start() - i * 120) / 900f;
                if (age < 0 || age > 1) continue;
                double grown = radius * (1 - (1 - age) * (1 - age));
                int alpha = (int) (255 * (1 - age));
                ring(lines, entry, c.x, c.y + 0.04, c.z, 0.2 + grown, alpha << 24 | Config.accent() & 0xFFFFFF, 6f);
            }
        }
    }

    private static Box boxOf(Entity entity, float tick) {
        Vec3d move = entity.getLerpedPos(tick).subtract(entity.getEntityPos());
        return entity.getBoundingBox().offset(move.x, move.y, move.z);
    }

    private static void ring(VertexConsumer lines, MatrixStack.Entry entry, double x, double y, double z,
                             double radius, int color, float width) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            double b = Math.PI * 2 * (i + 1) / 40;
            line(lines, entry, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius,
                    x + Math.cos(b) * radius, y, z + Math.sin(b) * radius, color, width);
        }
    }

    /** Draws the box edges. part = 1 gives full edges, less than 0.5 gives only the corners. */
    private static void frame(VertexConsumer lines, MatrixStack.Entry entry, Box box, double part, int color, float width) {
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                for (int k = 0; k < 2; k++) {
                    double x = xs[i], y = ys[j], z = zs[k];
                    // With full edges each edge is drawn once, from its lower end.
                    if (part < 1 || i == 0) line(lines, entry, x, y, z, x + (xs[1 - i] - x) * part, y, z, color, width);
                    if (part < 1 || j == 0) line(lines, entry, x, y, z, x, y + (ys[1 - j] - y) * part, z, color, width);
                    if (part < 1 || k == 0) line(lines, entry, x, y, z, x, y, z + (zs[1 - k] - z) * part, color, width);
                }
            }
        }
    }

    private static void line(VertexConsumer lines, MatrixStack.Entry entry, double x1, double y1, double z1,
                             double x2, double y2, double z2, int color, float width) {
        Vec3d n = new Vec3d(x2 - x1, y2 - y1, z2 - z1).normalize();
        lines.vertex(entry, (float) x1, (float) y1, (float) z1).color(color)
                .normal(entry, (float) n.x, (float) n.y, (float) n.z).lineWidth(width);
        lines.vertex(entry, (float) x2, (float) y2, (float) z2).color(color)
                .normal(entry, (float) n.x, (float) n.y, (float) n.z).lineWidth(width);
    }
}
