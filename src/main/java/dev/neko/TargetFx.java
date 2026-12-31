package dev.neko;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** The glowing TargetESP styles. All of them are made of quads with soft edges. */
public final class TargetFx {
    /** Four rounded corners around the target that turn to the camera and slowly swing. */
    public static void brackets(VertexConsumer quads, MatrixStack.Entry entry, Box box, Vec3d right, Vec3d up,
                                Vec3d forward, double time, int color) {
        double width = box.maxX - box.minX;
        // Moved towards the camera so that the body does not hide the corners.
        Vec3d center = box.getCenter().subtract(forward.multiply(width));
        double size = width * 0.8 + Math.sin(time * 2) * 0.04;
        double turn = Math.sin(time * 0.7) * 0.5;
        double arm = size * 0.45;
        double bend = size * 0.2;
        for (int corner = 0; corner < 4; corner++) {
            double angle = turn + corner * Math.PI / 2;
            Vec3d x = right.multiply(Math.cos(angle)).add(up.multiply(Math.sin(angle)));
            Vec3d y = right.multiply(-Math.sin(angle)).add(up.multiply(Math.cos(angle)));
            // The top right corner: a straight piece, a round turn and another straight piece.
            Vec3d[] path = new Vec3d[9];
            path[0] = at(center, x, y, size - bend - arm, size);
            for (int i = 0; i <= 6; i++) {
                double a = Math.PI / 2 * (1 - i / 6.0);
                path[i + 1] = at(center, x, y, size - bend + Math.cos(a) * bend, size - bend + Math.sin(a) * bend);
            }
            path[8] = at(center, x, y, size, size - bend - arm);
            for (int i = 0; i + 1 < path.length; i++) {
                glowLine(quads, entry, path[i], path[i + 1], forward, 0.11, fade(color, 0.45));
                glowLine(quads, entry, path[i], path[i + 1], forward, 0.04, color);
            }
        }
    }

    /** Two comets with long tails flying around the target. */
    public static void comets(VertexConsumer quads, MatrixStack.Entry entry, Box box, Vec3d right, Vec3d up,
                              double time, int color) {
        Vec3d center = box.getCenter();
        double radius = (box.maxX - box.minX) * 0.95;
        for (int comet = 0; comet < 2; comet++) {
            for (int i = 0; i < 28; i++) {
                double a = time * 2 + comet * Math.PI - i * 0.075;
                Vec3d at = center.add(Math.cos(a) * radius,
                        Math.sin(a * 0.9 + comet * 2) * (box.maxY - box.minY) * 0.22, Math.sin(a) * radius);
                double left = 1 - i / 28.0;
                glow(quads, entry, at, right, up, 0.04 + 0.11 * left, fade(color, 0.75 * left));
            }
        }
    }

    /** A ring that goes up and down and leaves a fading wall behind itself. */
    public static void ring(VertexConsumer quads, MatrixStack.Entry entry, Box box, double time, int color) {
        Vec3d center = box.getCenter();
        double radius = (box.maxX - box.minX) * 0.85;
        double height = box.maxY - box.minY;
        double y = box.minY + height * (0.5 + 0.5 * Math.sin(time));
        // The tail is below while the ring goes up and above while it goes down.
        double tail = Math.max(box.minY, Math.min(box.maxY, y - Math.cos(time) * height * 0.3)) - y;
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            double b = Math.PI * 2 * (i + 1) / 40;
            double ax = center.x + Math.cos(a) * radius, az = center.z + Math.sin(a) * radius;
            double bx = center.x + Math.cos(b) * radius, bz = center.z + Math.sin(b) * radius;
            vertex(quads, entry, new Vec3d(ax, y, az), fade(color, 0.8));
            vertex(quads, entry, new Vec3d(bx, y, bz), fade(color, 0.8));
            vertex(quads, entry, new Vec3d(bx, y + tail, bz), fade(color, 0));
            vertex(quads, entry, new Vec3d(ax, y + tail, az), fade(color, 0));
            vertex(quads, entry, new Vec3d(ax, y - 0.02, az), color);
            vertex(quads, entry, new Vec3d(bx, y - 0.02, bz), color);
            vertex(quads, entry, new Vec3d(bx, y + 0.02, bz), color);
            vertex(quads, entry, new Vec3d(ax, y + 0.02, az), color);
        }
    }

    /** Three tilted rings turning around the target like the orbits of an atom. */
    public static void orbits(VertexConsumer quads, MatrixStack.Entry entry, Box box, Vec3d forward, double time, int color) {
        Vec3d center = box.getCenter();
        double radius = (box.maxY - box.minY) * 0.55;
        for (int ring = 0; ring < 3; ring++) {
            double turn = time * 0.8 + ring * Math.PI / 3;
            Vec3d x = new Vec3d(Math.cos(turn), 0, Math.sin(turn));
            Vec3d y = new Vec3d(-Math.sin(turn) * 0.5, 0.86, Math.cos(turn) * 0.5);
            for (int i = 0; i < 36; i++) {
                double a = Math.PI * 2 * i / 36, b = Math.PI * 2 * (i + 1) / 36;
                double bright = 0.25 + 0.75 * Math.pow(0.5 + 0.5 * Math.cos(a - time * 3 - ring * 2), 3);
                glowLine(quads, entry, at(center, x, y, Math.cos(a) * radius, Math.sin(a) * radius),
                        at(center, x, y, Math.cos(b) * radius, Math.sin(b) * radius), forward, 0.035, fade(color, bright));
            }
        }
    }

    /** A column of light around the target with sparks rising inside. */
    public static void pillar(VertexConsumer quads, MatrixStack.Entry entry, Box box, Vec3d right, Vec3d up, double time, int color) {
        Vec3d center = box.getCenter();
        double radius = (box.maxX - box.minX) * 0.8, top = box.maxY + 0.6;
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24, b = Math.PI * 2 * (i + 1) / 24;
            double ax = center.x + Math.cos(a) * radius, az = center.z + Math.sin(a) * radius;
            double bx = center.x + Math.cos(b) * radius, bz = center.z + Math.sin(b) * radius;
            double strength = 0.22 + 0.2 * Math.sin(time * 3 + i * 0.8);
            vertex(quads, entry, new Vec3d(ax, box.minY, az), fade(color, strength));
            vertex(quads, entry, new Vec3d(bx, box.minY, bz), fade(color, strength));
            vertex(quads, entry, new Vec3d(bx, top, bz), fade(color, 0));
            vertex(quads, entry, new Vec3d(ax, top, az), fade(color, 0));
        }
        for (int i = 0; i < 10; i++) {
            double rise = (time * 0.35 + i * 0.1) % 1;
            double a = i * 2.4 + time;
            glow(quads, entry, new Vec3d(center.x + Math.cos(a) * radius * 0.9, box.minY + rise * (top - box.minY),
                    center.z + Math.sin(a) * radius * 0.9), right, up, 0.07, fade(color, 1 - rise));
        }
    }

    /** A magic seal on the ground: two circles and two triangles turning against each other. */
    public static void seal(VertexConsumer quads, MatrixStack.Entry entry, Box box, double time, int color) {
        Vec3d center = new Vec3d(box.getCenter().x, box.minY + 0.03, box.getCenter().z);
        double radius = (box.maxX - box.minX) * 1.4;
        for (double r : new double[]{radius, radius * 0.82}) {
            for (int i = 0; i < 40; i++) flat(quads, entry, center, Math.PI * 2 * i / 40, r, Math.PI * 2 * (i + 1) / 40, r, color);
        }
        for (int triangle = 0; triangle < 2; triangle++) {
            double turn = (triangle == 0 ? time : -time) * 0.6 + triangle * Math.PI / 3;
            for (int i = 0; i < 3; i++) {
                flat(quads, entry, center, turn + i * Math.PI * 2 / 3, radius * 0.82,
                        turn + (i + 1) * Math.PI * 2 / 3, radius * 0.82, fade(color, 0.8));
            }
        }
    }

    private static void flat(VertexConsumer quads, MatrixStack.Entry entry, Vec3d center, double a, double ra,
                             double b, double rb, int color) {
        Vec3d from = center.add(Math.cos(a) * ra, 0, Math.sin(a) * ra);
        Vec3d to = center.add(Math.cos(b) * rb, 0, Math.sin(b) * rb);
        Vec3d along = to.subtract(from).normalize();
        Vec3d side = new Vec3d(-along.z, 0, along.x).multiply(0.022);
        vertex(quads, entry, from.add(side), color);
        vertex(quads, entry, to.add(side), color);
        vertex(quads, entry, to.subtract(side), color);
        vertex(quads, entry, from.subtract(side), color);
    }

    /** Pink hearts that fly around the target. */
    public static void hearts(VertexConsumer quads, MatrixStack.Entry entry, Box box, Vec3d right, Vec3d up, double time) {
        Vec3d center = box.getCenter();
        double radius = (box.maxX - box.minX) * 1.1, height = box.maxY - box.minY;
        for (int i = 0; i < 7; i++) {
            double a = time + i * Math.PI * 2 / 7;
            Vec3d middle = center.add(Math.cos(a) * radius, Math.sin(time * 1.5 + i * 2) * height * 0.35, Math.sin(a) * radius);
            double s = 0.11 + 0.015 * Math.sin(time * 5 + i);
            Vec3d tip = at(middle, right, up, 0, -s);
            for (int side = -1; side <= 1; side += 2) {
                Vec3d edge = at(middle, right, up, side * s, s * 0.25);
                Vec3d round = at(middle, right, up, side * s * 0.55, s * 0.75);
                Vec3d notch = at(middle, right, up, 0, s * 0.35);
                vertex(quads, entry, tip, 0xF0FF5C8A);
                vertex(quads, entry, edge, 0xF0FF5C8A);
                vertex(quads, entry, round, 0xF0FF8FB0);
                vertex(quads, entry, notch, 0xF0FF8FB0);
            }
        }
    }

    private static Vec3d at(Vec3d center, Vec3d x, Vec3d y, double a, double b) {
        return center.add(x.multiply(a)).add(y.multiply(b));
    }

    private static int fade(int color, double part) {
        return (int) ((color >>> 24) * part) << 24 | color & 0xFFFFFF;
    }

    /** A line that is solid in the middle and fades to the sides. */
    private static void glowLine(VertexConsumer quads, MatrixStack.Entry entry, Vec3d a, Vec3d b, Vec3d forward,
                                 double width, int color) {
        Vec3d side = b.subtract(a).crossProduct(forward).normalize().multiply(width);
        int edge = fade(color, 0);
        for (int k = -1; k <= 1; k += 2) {
            Vec3d shift = side.multiply(k);
            vertex(quads, entry, a, color);
            vertex(quads, entry, b, color);
            vertex(quads, entry, b.add(shift), edge);
            vertex(quads, entry, a.add(shift), edge);
        }
    }

    /** A round spot that fades to its edge and faces the camera. */
    private static void glow(VertexConsumer quads, MatrixStack.Entry entry, Vec3d center, Vec3d right, Vec3d up,
                             double radius, int color) {
        int edge = fade(color, 0);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            double b = Math.PI * 2 * (i + 1) / 10;
            vertex(quads, entry, center, color);
            vertex(quads, entry, at(center, right, up, Math.cos(a) * radius, Math.sin(a) * radius), edge);
            vertex(quads, entry, at(center, right, up, Math.cos(b) * radius, Math.sin(b) * radius), edge);
            vertex(quads, entry, center, color);
        }
    }

    private static void vertex(VertexConsumer quads, MatrixStack.Entry entry, Vec3d at, int color) {
        quads.vertex(entry, (float) at.x, (float) at.y, (float) at.z).color(color);
    }
}
