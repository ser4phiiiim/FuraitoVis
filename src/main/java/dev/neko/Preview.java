package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A small 3D picture of a cosmetic item. It is painted into a texture once and then drawn as one
 * rectangle: thousands of small fills every frame brought the menu down to a few frames a second.
 */
public final class Preview {
    private record Face(float[] p, double depth, int color) {}

    /** The painted area around the centre of the item, in menu units. */
    private static final int W = 100, H = 60;
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static int made;

    public static void draw(DrawContext context, Cosmetics.Category category, int item, int color,
                            float cx, float cy, float size) {
        var client = MinecraftClient.getInstance();
        // A little finer than the screen, so it stays sharp when the menu is enlarged.
        int k = Math.max(2, Math.min(6, (int) Math.ceil(client.getWindow().getScaleFactor() * 1.15)));
        String key = category.name() + item + ':' + color + ':' + Cosmetics.height(category) + ':' + size + ':' + k;
        Identifier id = CACHE.get(key);
        if (id == null) {
            // Colours and heights make new pictures; start over before they pile up.
            if (CACHE.size() >= 160) {
                CACHE.values().forEach(client.getTextureManager()::destroyTexture);
                CACHE.clear();
            }
            NativeImage image = new NativeImage(W * k, H * k, true);
            for (Face face : faces(category, item, color, W / 2f, H / 2f, size)) paint(image, face, k);
            var texture = new NativeImageBackedTexture(() -> "neko preview", image);
            id = Identifier.of("neko", "preview/" + made++);
            client.getTextureManager().registerTexture(id, texture);
            texture.upload();
            CACHE.put(key, id);
        }
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(cx - W / 2f, cy - H / 2f);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, W, H, W * k, H * k, W * k, H * k, -1);
        context.getMatrices().popMatrix();
    }

    /** A whole character of the Anime Model, seen a little from the side. */
    static void doll(DrawContext context, int character, float cx, float cy) {
        doll(context, character, cx, cy, 1);
    }

    /** With zoom the picture is painted finer, so that a big doll stays sharp. */
    static void doll(DrawContext context, int character, float cx, float cy, float zoom) {
        var client = MinecraftClient.getInstance();
        int k = Math.max(2, Math.min(10, (int) Math.ceil(client.getWindow().getScaleFactor() * zoom * 1.15)));
        String key = "doll" + character + ':' + k;
        Identifier id = CACHE.get(key);
        if (id == null) {
            List<Face> faces = new ArrayList<>();
            float w = W / 2f, h = 80 / 2f;
            float scale = 31;
            // The feet stand at zero, so the middle of the picture is half of the height.
            java.util.function.DoubleFunction<Cosmetics.Boxes> at = base -> (x1, y1, z1, x2, y2, z2, c) ->
                    add(faces, x1, y1 + base - 1.0, z1, x2, y2 + base - 1.0, z2, c, -0.4, w, h, scale);
            double s = AnimeModel.SHORT, big = AnimeModel.HEAD;
            Cosmetics.Boxes head = at.apply(1.5 * s), body = at.apply(0), arm = at.apply(1.36 * s), leg = at.apply(0.75 * s);
            AnimeModel.use(character);
            AnimeModel.head((x1, y1, z1, x2, y2, z2, c) -> head.box(x1 * big, y1 * big, z1 * big, x2 * big, y2 * big, z2 * big, c));
            AnimeModel.body((x1, y1, z1, x2, y2, z2, c) -> body.box(x1, y1 * s, z1, x2, y2 * s, z2, c));
            for (int side = -1; side <= 1; side += 2) {
                AnimeModel.arm((x1, y1, z1, x2, y2, z2, c) -> arm.box(x1, y1 * s, z1, x2, y2 * s, z2, c), side);
                AnimeModel.leg((x1, y1, z1, x2, y2, z2, c) -> leg.box(x1, y1 * s, z1, x2, y2 * s, z2, c), side);
            }
            faces.sort(Comparator.comparingDouble(Face::depth));
            NativeImage image = new NativeImage(W * k, 80 * k, true);
            for (Face face : faces) paint(image, face, k);
            var texture = new NativeImageBackedTexture(() -> "neko doll", image);
            id = Identifier.of("neko", "preview/" + made++);
            client.getTextureManager().registerTexture(id, texture);
            texture.upload();
            CACHE.put(key, id);
        }
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(cx - W / 2f * zoom, cy - 40 * zoom);
        context.getMatrices().scale(zoom, zoom);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, W, 80, W * k, 80 * k, W * k, 80 * k, -1);
        context.getMatrices().popMatrix();
    }

    private static List<Face> faces(Cosmetics.Category category, int item, int color, float cx, float cy, float size) {
        List<Face> faces = new ArrayList<>();
        // Back items are shown from behind.
        double turn = category.onHead || category == Cosmetics.Category.SHOULDER ? 0.55 : Math.PI - 0.55;
        double middle;
        float scale;
        if (category.onHead) {
            boolean glasses = category == Cosmetics.Category.GLASSES;
            middle = glasses ? 0.26 : 0.42;
            scale = size / (glasses ? 0.68f : 0.95f);
        } else if (category == Cosmetics.Category.SHOULDER) {
            middle = 1.6;
            scale = size / 1.0f;
        } else {
            middle = 1.09;
            scale = size / 1.08f;
        }
        Cosmetics.Boxes boxes = (x1, y1, z1, x2, y2, z2, c) ->
                add(faces, x1, y1 - middle, z1, x2, y2 - middle, z2, c, turn, cx, cy, scale);

        // A gray mannequin so that it is clear where the item goes.
        if (category.onHead) {
            boxes.box(-0.25, 0, -0.25, 0.25, 0.5, 0.25, 0x56657A);
            if (category == Cosmetics.Category.GLASSES) {
                boxes.box(-0.16, 0.19, 0.25, -0.08, 0.25, 0.26, 0x1B1F2A);
                boxes.box(0.08, 0.19, 0.25, 0.16, 0.25, 0.26, 0x1B1F2A);
            }
        } else {
            boxes.box(-0.25, 0.72, -0.125, 0.25, 1.42, 0.125, 0x56657A);
            boxes.box(-0.22, 1.43, -0.22, 0.22, 1.62, 0.22, 0x46546A);
        }
        int mannequin = faces.size();
        Cosmetics.build(category, item, boxes, color);

        // Seen from behind, capes and back items are always in front of the body. Sorting all the
        // faces together would let the big torso faces cover parts of them.
        if (category == Cosmetics.Category.BACK || category == Cosmetics.Category.CAPE) {
            faces.subList(0, mannequin).sort(Comparator.comparingDouble(Face::depth));
            faces.subList(mannequin, faces.size()).sort(Comparator.comparingDouble(Face::depth));
        } else {
            faces.sort(Comparator.comparingDouble(Face::depth));
        }
        return faces;
    }

    private static void add(List<Face> faces, double x1, double y1, double z1, double x2, double y2, double z2,
                            int color, double turn, float cx, float cy, float scale) {
        double[][] p = {
                {x1, y1, z1}, {x2, y1, z1}, {x2, y2, z1}, {x1, y2, z1},
                {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2}
        };
        int[][] corners = {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {3, 2, 6, 7}, {4, 5, 1, 0}};
        double[][] normals = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        double[] shades = {0.75, 0.95, 0.65, 0.65, 1.0, 0.5};
        double tip = 0.4;
        for (int f = 0; f < 6; f++) {
            double[] n = normals[f];
            double nz = n[0] * Math.sin(turn) + n[2] * Math.cos(turn);
            if (nz * Math.cos(tip) + n[1] * Math.sin(tip) <= 0) continue;
            float[] points = new float[8];
            double depth = 0;
            for (int i = 0; i < 4; i++) {
                double[] v = p[corners[f][i]];
                double x = v[0] * Math.cos(turn) - v[2] * Math.sin(turn);
                double z = v[0] * Math.sin(turn) + v[2] * Math.cos(turn);
                points[i * 2] = (float) (cx - x * scale);
                points[i * 2 + 1] = (float) (cy - (v[1] * Math.cos(tip) - z * Math.sin(tip)) * scale);
                depth += (z * Math.cos(tip) + v[1] * Math.sin(tip)) / 4;
            }
            int argb = 0xFF000000
                    | (int) ((color >> 16 & 255) * shades[f]) << 16
                    | (int) ((color >> 8 & 255) * shades[f]) << 8
                    | (int) ((color & 255) * shades[f]);
            faces.add(new Face(points, depth, argb));
        }
    }

    /** Fills the face row by row into the picture. */
    private static void paint(NativeImage image, Face face, int k) {
        float[] p = face.p;
        float top = Math.min(Math.min(p[1], p[3]), Math.min(p[5], p[7])) * k;
        float bottom = Math.max(Math.max(p[1], p[3]), Math.max(p[5], p[7])) * k;
        for (int row = Math.max(0, Math.round(top)); row < Math.min(image.getHeight(), Math.round(bottom)); row++) {
            float at = row + 0.5f;
            float left = Float.MAX_VALUE;
            float right = -Float.MAX_VALUE;
            for (int i = 0; i < 8; i += 2) {
                float x1 = p[i] * k, y1 = p[i + 1] * k;
                float x2 = p[(i + 2) % 8] * k, y2 = p[(i + 3) % 8] * k;
                if (y1 <= at == y2 <= at) continue;
                float x = x1 + (at - y1) / (y2 - y1) * (x2 - x1);
                left = Math.min(left, x);
                right = Math.max(right, x);
            }
            if (right <= left) continue;
            int to = Math.min(image.getWidth(), Math.max(Math.round(left) + 1, Math.round(right)));
            for (int column = Math.max(0, Math.round(left)); column < to; column++) image.setColorArgb(column, row, face.color);
        }
    }
}
