package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A small 3D picture of a cosmetic item, drawn in the menu with sheared rectangles. */
public final class Preview {
    private record Face(float[] p, double depth, int color) {}

    public static void draw(DrawContext context, Cosmetics.Category category, int item, int color,
                            float cx, float cy, float size) {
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
        for (Face face : faces) quad(context, face.p, face.color);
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

    /**
     * Fills the face row by row in screen pixels. Plain upright fills only: some clients lose
     * shapes drawn through a slanted matrix.
     */
    private static void quad(DrawContext context, float[] p, int color) {
        float k = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        float top = Math.min(Math.min(p[1], p[3]), Math.min(p[5], p[7])) * k;
        float bottom = Math.max(Math.max(p[1], p[3]), Math.max(p[5], p[7])) * k;
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1 / k, 1 / k);
        for (int row = Math.round(top); row < Math.round(bottom); row++) {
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
            if (right > left) context.fill(Math.round(left), row, Math.max(Math.round(left) + 1, Math.round(right)), row + 1, color);
        }
        context.getMatrices().popMatrix();
    }
}
