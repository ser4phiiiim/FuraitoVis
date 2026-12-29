package dev.furaito;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;

import java.awt.Color;

/** Paints the enchantment glint in the chosen style and puts it in place of the game's texture. */
public final class Glint {
    private static final Identifier[] IDS = {
            Identifier.ofVanilla("textures/misc/enchanted_glint_item.png"),
            Identifier.ofVanilla("textures/misc/enchanted_glint_armor.png")};
    private static final int SIZE = 128;
    private static final Texture[] OWN = new Texture[IDS.length];
    private static String painted = "";

    private static final class Texture extends NativeImageBackedTexture {
        Texture(NativeImage image) {
            super(() -> "furaito glint", image);
            // The glint scrolls, so the picture has to repeat.
            sampler = RenderSystem.getSamplerCache().getRepeated(FilterMode.LINEAR);
        }
    }

    public static void tick(MinecraftClient client) {
        TextureManager textures = client.getTextureManager();
        if (!Module.GLINT.enabled) {
            if (OWN[0] != null) {
                for (int i = 0; i < IDS.length; i++) {
                    textures.destroyTexture(IDS[i]);
                    OWN[i] = null;
                }
            }
            return;
        }
        int style = Module.GLINT.setting(0);
        String wanted = style + ":" + (style == 1 ? Config.rgb() : 0);
        for (int i = 0; i < IDS.length; i++) {
            // A resource reload puts the file texture back: then ours is registered again.
            if (OWN[i] != null && wanted.equals(painted) && textures.getTexture(IDS[i]) == OWN[i]) continue;
            OWN[i] = new Texture(paint(style));
            textures.registerTexture(IDS[i], OWN[i]);
        }
        painted = wanted;
    }

    private static NativeImage paint(int style) {
        NativeImage image = new NativeImage(SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double u = x * Math.PI * 2 / SIZE;
                double v = y * Math.PI * 2 / SIZE;
                double wave = Math.sin(2 * u + v + 1.3 * Math.sin(u - 2 * v));
                double glow = Math.pow(Math.max(0, wave), 5)
                        + 0.5 * Math.pow(Math.max(0, Math.sin(u - 3 * v + Math.sin(2 * u))), 12);
                double t = (Math.sin(u + v) + 1) / 2;
                int color = switch (style) {
                    case 1 -> Config.rgb();
                    case 2 -> Color.HSBtoRGB((x + y) / (float) SIZE, 0.75f, 1f);
                    case 3 -> Ui.mix(0xFFFF3B1F, 0xFFFFC23A, (float) t);
                    case 4 -> Ui.mix(0xFF3FA9FF, 0xFFD8F6FF, (float) t);
                    case 5 -> 0xFFFFFF;
                    default -> Ui.mix(0xFF3CEBC8, 0xFF965AFF, (float) t);
                };
                if (style == 5) glow = star(x, y);
                double k = Math.min(1, glow);
                int r = (int) ((color >> 16 & 255) * k);
                int g = (int) ((color >> 8 & 255) * k);
                int b = (int) ((color & 255) * k);
                image.setColorArgb(x, y, 0xFF000000 | r << 16 | g << 8 | b);
            }
        }
        return image;
    }

    /** Small crosses scattered in a fixed pattern. */
    private static double star(int x, int y) {
        double best = 0;
        for (int i = 0; i < 14; i++) {
            int dx = Math.floorMod(x - i * 53 - 7 + SIZE / 2, SIZE) - SIZE / 2;
            int dy = Math.floorMod(y - i * 31 - i * i * 5 + SIZE / 2, SIZE) - SIZE / 2;
            double arm = 4 + i % 3 * 3;
            double cross = dx == 0 || dy == 0 ? 1 - (Math.abs(dx) + Math.abs(dy)) / arm : 0;
            double core = 1 - Math.hypot(dx, dy) / 3;
            best = Math.max(best, Math.max(cross, core));
        }
        return best;
    }
}
