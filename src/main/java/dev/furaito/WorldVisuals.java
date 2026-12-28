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

import java.util.ArrayList;
import java.util.List;

/** Lines drawn in the world. They are depth tested, so nothing shows through walls. */
public final class WorldVisuals {
    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;
        if (!Module.HITBOXES.enabled && !Module.TARGET_ESP.enabled && Effects.RINGS.isEmpty() && Sparks.empty()
                && Effects.TRAIL.isEmpty()) return;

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
            if (style == 4) {
                spiral(lines, entry, center.x, box.minY, center.z, radius, height, time);
            } else if (style == 6) {
                square(lines, entry, center, radius * 1.3, time, client.gameRenderer.getCamera().getYaw());
            } else if (style == 3 || style == 5) {
                // These are made of quads and drawn after all the lines.
            } else if (style == 2) {
                double pulse = 0.1 + 0.08 * Math.sin(time * 2);
                frame(lines, entry, box.expand(pulse), 0.3, Config.accent(), 4f);
            } else {
                for (int i = 0; i <= style; i++) {
                    double y = box.minY + height * (0.5 + 0.5 * Math.sin(time + i * Math.PI));
                    ring(lines, entry, center.x, y, center.z, radius, Config.accent(), 4f);
                }
            }
        }

        if (Module.TRAIL.enabled && Module.TRAIL.setting(0) == 1) trailLines(lines, entry, camera, tick);

        // Quads go last: asking for another layer finishes the lines.
        boolean ghosts = Module.TARGET_ESP.enabled && target != null && !target.isInvisible()
                && (Module.TARGET_ESP.setting(0) == 3 || Module.TARGET_ESP.setting(0) == 5);
        boolean ribbon = Module.TRAIL.enabled && Module.TRAIL.setting(0) == 0 && !Effects.TRAIL.isEmpty();
        if (!Sparks.empty() || ghosts || ribbon) {
            VertexConsumer quads = context.consumers().getBuffer(RenderLayers.debugQuads());
            if (ribbon) ribbon(quads, entry, camera, tick);
            if (ghosts) {
                Box box = boxOf(target, tick).offset(-camera.x, -camera.y, -camera.z);
                double time = System.currentTimeMillis() % 1_000_000L * 0.0015 * (Module.TARGET_ESP.setting(1) + 1);
                if (Module.TARGET_ESP.setting(0) == 3) ghosts(quads, entry, box, time);
                else crystals(quads, entry, box, time);
            }
            if (!Sparks.empty()) Sparks.render(quads, entry, camera);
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

    private static void spiral(VertexConsumer lines, MatrixStack.Entry entry, double x, double y, double z,
                               double radius, double height, double time) {
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 40; i++) {
                double a = time * 2 + strand * Math.PI + i * 0.3;
                double b = a + 0.3;
                int color = (int) (255 * (0.3 + 0.7 * i / 40.0)) << 24 | Config.accent() & 0xFFFFFF;
                line(lines, entry, x + Math.cos(a) * radius, y + height * i / 40.0, z + Math.sin(a) * radius,
                        x + Math.cos(b) * radius, y + height * (i + 1) / 40.0, z + Math.sin(b) * radius, color, 4f);
            }
        }
    }

    /** A square that faces the camera and turns around its middle. */
    private static void square(VertexConsumer lines, MatrixStack.Entry entry, Vec3d center, double size, double time,
                               float cameraYaw) {
        double yaw = Math.toRadians(cameraYaw);
        for (int i = 0; i < 4; i++) {
            double a = time + i * Math.PI / 2;
            double b = a + Math.PI / 2;
            double ax = Math.cos(a) * size, bx = Math.cos(b) * size;
            line(lines, entry, center.x - Math.cos(yaw) * ax, center.y + Math.sin(a) * size, center.z - Math.sin(yaw) * ax,
                    center.x - Math.cos(yaw) * bx, center.y + Math.sin(b) * size, center.z - Math.sin(yaw) * bx,
                    Config.accent(), 5f);
        }
    }

    /** Three glowing comets flying around the target. */
    private static void ghosts(VertexConsumer quads, MatrixStack.Entry entry, Box box, double time) {
        Vec3d center = box.getCenter();
        double radius = (box.maxX - box.minX) * 0.9;
        for (int g = 0; g < 3; g++) {
            for (int i = 0; i < 18; i++) {
                double a = time * 2 + g * Math.PI * 2 / 3 - i * 0.13;
                Vec3d at = center.add(Math.cos(a) * radius, Math.sin(a * 1.3 + g * 2) * (box.maxY - box.minY) * 0.35,
                        Math.sin(a) * radius);
                int color = (int) (230 * (1 - i / 18.0)) << 24 | Config.accent() & 0xFFFFFF;
                diamond(quads, entry, at, 0.09 * (1 - i / 24.0), 0.09 * (1 - i / 24.0), color);
            }
        }
    }

    private static void crystals(VertexConsumer quads, MatrixStack.Entry entry, Box box, double time) {
        Vec3d center = box.getCenter();
        double radius = (box.maxX - box.minX) * 1.1;
        for (int i = 0; i < 6; i++) {
            double a = time + i * Math.PI / 3;
            Vec3d at = center.add(Math.cos(a) * radius, (i % 3 - 1) * 0.45 + Math.sin(time * 2 + i) * 0.1,
                    Math.sin(a) * radius);
            diamond(quads, entry, at, 0.09, 0.22, Config.accent());
        }
    }

    /** An eight sided crystal; its sides have different brightness so that the shape is visible. */
    private static void diamond(VertexConsumer quads, MatrixStack.Entry entry, Vec3d at, double width, double height,
                                int color) {
        Vec3d[] sides = {at.add(width, 0, 0), at.add(0, 0, width), at.add(-width, 0, 0), at.add(0, 0, -width)};
        double[] shades = {1.0, 0.8, 0.6, 0.8};
        for (int i = 0; i < 4; i++) {
            int shaded = color & 0xFF000000 | (int) ((color >> 16 & 255) * shades[i]) << 16
                    | (int) ((color >> 8 & 255) * shades[i]) << 8 | (int) ((color & 255) * shades[i]);
            for (int up = -1; up <= 1; up += 2) {
                Vec3d tip = at.add(0, up * height, 0);
                Sparks.quad(quads, entry, sides[i], sides[(i + 1) % 4], tip, tip, shaded);
            }
        }
    }

    /** The points of the trail from the newest, which follows the player smoothly. */
    private static List<Effects.Ring> trailPoints(float tick) {
        List<Effects.Ring> points = new ArrayList<>();
        points.add(new Effects.Ring(MinecraftClient.getInstance().player.getLerpedPos(tick), System.currentTimeMillis()));
        // The last saved point is the current position, which is ahead of the drawn model.
        for (int i = Effects.TRAIL.size() - 2; i >= 0; i--) points.add(Effects.TRAIL.get(i));
        return points;
    }

    private static int trailColor(Effects.Ring point, int strength) {
        long length = new long[]{400, 800, 1600}[Module.TRAIL.setting(1)];
        float left = Math.max(0, 1 - (System.currentTimeMillis() - point.start()) / (float) length);
        return (int) (strength * left) << 24 | Config.accent() & 0xFFFFFF;
    }

    private static void ribbon(VertexConsumer quads, MatrixStack.Entry entry, Vec3d camera, float tick) {
        List<Effects.Ring> points = trailPoints(tick);
        for (int i = 0; i + 1 < points.size(); i++) {
            Vec3d a = points.get(i).center().subtract(camera);
            Vec3d b = points.get(i + 1).center().subtract(camera);
            int first = trailColor(points.get(i), 170);
            int second = trailColor(points.get(i + 1), 170);
            quads.vertex(entry, (float) a.x, (float) a.y + 0.15f, (float) a.z).color(first);
            quads.vertex(entry, (float) a.x, (float) a.y + 0.9f, (float) a.z).color(first);
            quads.vertex(entry, (float) b.x, (float) b.y + 0.9f, (float) b.z).color(second);
            quads.vertex(entry, (float) b.x, (float) b.y + 0.15f, (float) b.z).color(second);
        }
    }

    private static void trailLines(VertexConsumer lines, MatrixStack.Entry entry, Vec3d camera, float tick) {
        List<Effects.Ring> points = trailPoints(tick);
        for (int i = 0; i + 1 < points.size(); i++) {
            Vec3d a = points.get(i).center().subtract(camera);
            Vec3d b = points.get(i + 1).center().subtract(camera);
            if (a.squaredDistanceTo(b) < 1.0E-6) continue;
            for (double height : new double[]{0.1, 0.9}) {
                line(lines, entry, a.x, a.y + height, a.z, b.x, b.y + height, b.z, trailColor(points.get(i), 255), 3f);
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
