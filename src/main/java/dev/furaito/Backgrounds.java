package dev.furaito;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/** Menu pictures: the built-in ones and everything the player puts into config/furaito/backgrounds. */
public final class Backgrounds {
    public static final class Entry {
        public final String id;
        public final String title;
        private final Path file;
        private boolean loading;
        public Identifier sharp, blurred, thumb;
        private int width, height;

        private Entry(String id, String title, Path file) {
            this.id = id;
            this.title = title;
            this.file = file;
        }
    }

    private static final String[][] BUILT_IN = {{"peaks", "Туманные пики"}, {"sunset", "Закат"},
            {"night", "Лунная ночь"}, {"snow", "Снежная долина"}, {"nether", "Незер"}};

    private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Furaito pictures");
        thread.setDaemon(true);
        return thread;
    });

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static int textureNumber;

    public static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("furaito").resolve("backgrounds");
    }

    public static List<Entry> list() {
        if (ENTRIES.isEmpty()) rescan();
        return ENTRIES;
    }

    /** Adds the new files of the folder; pictures that are already loaded are kept. */
    public static void rescan() {
        if (ENTRIES.isEmpty()) {
            for (String[] b : BUILT_IN) ENTRIES.add(new Entry(b[0], b[1], null));
        }
        try {
            Files.createDirectories(folder());
            try (Stream<Path> files = Files.list(folder())) {
                files.sorted().forEach(file -> {
                    String name = file.getFileName().toString();
                    String lower = name.toLowerCase(java.util.Locale.ROOT);
                    if (!lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg")) return;
                    String id = "file:" + name;
                    if (ENTRIES.stream().noneMatch(e -> e.id.equals(id))) {
                        ENTRIES.add(new Entry(id, name.substring(0, name.lastIndexOf('.')), file));
                    }
                });
            }
        } catch (IOException e) {
            System.err.println("[Furaito] background folder: " + e.getMessage());
        }
    }

    public static Entry selected() {
        String id = Config.extra.getProperty("opt.bg", "peaks");
        for (Entry e : list()) if (e.id.equals(id)) return e;
        return list().get(0);
    }

    public static void select(Entry entry) {
        Config.extra.setProperty("opt.bg", entry.id);
        Config.save();
    }

    /** Reads and prepares the pictures off the render thread. */
    public static void load(Entry entry) {
        if (entry.loading) return;
        entry.loading = true;
        LOADER.execute(() -> {
            try (InputStream in = open(entry)) {
                BufferedImage source = ImageIO.read(in);
                if (source == null) return;
                double scale = Math.min(1, 1920.0 / Math.max(source.getWidth(), source.getHeight()));
                BufferedImage sharp = resize(source, (int) (source.getWidth() * scale), (int) (source.getHeight() * scale));
                BufferedImage small = sharp;
                // Halving step by step averages the pixels; scaling back up gives a smooth blur.
                while (small.getWidth() > 96) small = resize(small, small.getWidth() / 2, Math.max(1, small.getHeight() / 2));
                BufferedImage blurred = resize(resize(small, 320, Math.max(1, 320 * small.getHeight() / small.getWidth())),
                        960, Math.max(1, 960 * sharp.getHeight() / sharp.getWidth()));
                BufferedImage thumb = rounded(sharp, 480, 270, 36);
                byte[] a = png(sharp), b = png(blurred), c = png(thumb);
                MinecraftClient.getInstance().execute(() -> {
                    entry.width = sharp.getWidth();
                    entry.height = sharp.getHeight();
                    entry.sharp = register(a);
                    entry.blurred = register(b);
                    entry.thumb = register(c);
                });
            } catch (IOException | RuntimeException e) {
                System.err.println("[Furaito] background " + entry.title + ": " + e.getMessage());
            }
        });
    }

    private static InputStream open(Entry entry) throws IOException {
        if (entry.file != null) return Files.newInputStream(entry.file);
        InputStream in = Backgrounds.class.getResourceAsStream("/assets/furaito/textures/bg/" + entry.id + ".png");
        if (in == null) throw new IOException("missing");
        return in;
    }

    private static BufferedImage resize(BufferedImage image, int w, int h) {
        BufferedImage result = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, result.getWidth(), result.getHeight(), null);
        g.dispose();
        return result;
    }

    /** A preview with round corners, cut from the middle of the picture. */
    private static BufferedImage rounded(BufferedImage image, int w, int h, int radius) {
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, radius, radius));
        g.setComposite(java.awt.AlphaComposite.SrcIn);
        double scale = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
        int dw = (int) Math.ceil(image.getWidth() * scale);
        int dh = (int) Math.ceil(image.getHeight() * scale);
        g.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        g.dispose();
        return result;
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static Identifier register(byte[] data) {
        try {
            Identifier id = Identifier.of("furaito", "dynamic/bg" + textureNumber++);
            NativeImage image = NativeImage.read(new ByteArrayInputStream(data));
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(id::toString, image));
            return id;
        } catch (IOException e) {
            return null;
        }
    }

    /** Set while a screen with our picture is drawn: glass panes then show it blurred. */
    static boolean behind;

    /** Draws the chosen picture over the whole screen, filling it without stretching. */
    public static void draw(DrawContext context, int width, int height) {
        context.fill(0, 0, width, height, 0xFF101218);
        Entry e = selected();
        load(e);
        if (e.sharp == null) return;
        float scale = Math.max(width / (float) e.width, height / (float) e.height);
        int w = (int) Math.ceil(e.width * scale);
        int h = (int) Math.ceil(e.height * scale);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, e.sharp, (width - w) / 2, (height - h) / 2, 0, 0, w, h, w, h, w, h, -1);
        context.fill(0, 0, width, height, 0x30000000);
        context.fillGradient(0, height / 2, width, height, 0x00000000, 0x90000000);
    }

    /**
     * The blurred picture under a glass pane, slightly magnified like through a lens.
     * The matrices are the pane's own; sizes and the radius are in real pixels, k of them per unit.
     */
    static void frost(DrawContext context, float x, float y, int width, int height, int r, float k) {
        if (!behind) return;
        Entry e = selected();
        if (e.blurred == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        double factor = client.getWindow().getScaleFactor();
        float screenW = (float) (client.getWindow().getScaledWidth() * factor);
        float screenH = (float) (client.getWindow().getScaledHeight() * factor);
        float scale = Math.max(screenW / e.width, screenH / e.height);
        int tw = (int) Math.ceil(e.width * scale * 1.06f);
        int th = (int) Math.ceil(e.height * scale * 1.06f);
        float px = (float) ((context.getMatrices().m00 * x + context.getMatrices().m20) * factor);
        float py = (float) ((context.getMatrices().m11 * y + context.getMatrices().m21) * factor);
        float u = px + (tw - screenW) / 2;
        float v = py + (th - screenH) / 2;

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().scale(1 / k, 1 / k);
        for (int row = 0; row < r; row++) {
            int inset = Ui.inset(r, row);
            strip(context, e, inset, row, width - inset * 2, 1, u, v, tw, th);
            strip(context, e, inset, height - row - 1, width - inset * 2, 1, u, v, tw, th);
        }
        strip(context, e, 0, r, width, height - r * 2, u, v, tw, th);
        context.getMatrices().popMatrix();
    }

    private static void strip(DrawContext context, Entry e, int x, int y, int w, int h, float u, float v, int tw, int th) {
        if (w <= 0 || h <= 0) return;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, e.blurred, x, y, u + x, v + y, w, h, w, h, tw, th, -1);
    }
}
