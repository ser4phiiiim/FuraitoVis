package dev.neko;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Hats, glasses, back items, capes and shoulder pets made of small boxes. They are seen only by
 * the player who wears them, in third person. The same boxes are used for the menu previews.
 */
public final class Cosmetics {
    private static final int DARK = 0x1B1F2A;
    private static final int GOLD = 0xF2C14E;
    private static final int WHITE = 0xEEF4FB;
    private static final int RED = 0xE0455A;
    private static final int BROWN = 0x8A5A36;
    /** The player model is drawn a bit smaller than the block units used here. */
    private static final double SCALE = 0.9375;

    /** Receives the boxes of a model: x to the side, y up, z forward. */
    public interface Boxes {
        void box(double x1, double y1, double z1, double x2, double y2, double z2, int color);
    }

    public enum Category {
        HAT("Шляпы", true, "Цилиндр", "Корона", "Нимб", "Ушки", "Колпак", "Кепка", "Ковбойская", "Рога", "Санта", "Наушники", "Китайская", "Венок", "Лягушка",
                "Цветок", "Пропеллер", "Корона льда", "Шлем",
                "Галактика", "Корона дракона"),
        GLASSES("Очки", true, "Обычные", "Тёмные", "Монокль", "Визор", "3D", "Пиксельные", "Сердечки", "Круглые", "Кибер", "Нэко-визор"),
        BACK("Спина", false, "Рюкзак", "Крылья ангела", "Крылья демона", "Катана", "Джетпак", "Щит", "Бабочка", "Хвост лисы",
                "Крылья света", "Колчан", "Сфера", "Плавник", "Крылья Нэко", "Крылья феникса"),
        CAPE("Плащи", false, "Ровный", "С полосой", "Градиент", "Рваный", "Флаг"),
        SHOULDER("На плече", false, "Птичка", "Дрон", "Котик", "Призрак", "Кубик", "Аксолотль", "Лисёнок", "Лягушонок", "Дракончик"),
        /** Not a model on the body: replaces the look of every sword. */
        SWORD("Мечи", false, "Катана", "Алая катана", "Сакура", "Неон", "Лёд", "Огонь", "Кристалл", "Коса",
                "Тесак", "Кинжал",
                "Клинок бездны", "Изумрудный", "Молния", "Леденец", "Лунный", "Нефрит",
                "Деревянный", "Каменный", "Медный", "Железный", "Золотой", "Алмазный", "Незеритовый"),
        /** Last on purpose: it is not sent to other players, so their lists keep their places. */
        ARMOR("Броня", false, "Кожаная", "Кольчуга", "Медная", "Железная", "Золотая", "Алмазная", "Незеритовая",
                "Нефритовая", "Неоновая", "Сакура", "Пустота");

        public final String title;
        /** True when the item moves with the head, false when with the body. */
        public final boolean onHead;
        public final String[] items;

        Category(String title, boolean onHead, String... items) {
            this.title = title;
            this.onHead = onHead;
            this.items = items;
        }

        /** 0 is "nothing", otherwise the number of the item starting from 1. */
        public int selected() {
            return number("cos." + name(), 0, items.length + 1);
        }

        public void select(int item) {
            Config.extra.setProperty("cos." + name(), String.valueOf(item));
        }

        public int colorOption() {
            return number("cos." + name() + ".color", this == GLASSES ? 1 : 0, COLOR_NAMES.length);
        }

        public void nextColor() {
            Config.extra.setProperty("cos." + name() + ".color", String.valueOf((colorOption() + 1) % COLOR_NAMES.length));
        }
    }

    public static final String[] COLOR_NAMES = {"Клиента", "Чёрный", "Белый", "Красный", "Золото"};

    private static int number(String key, int fallback, int size) {
        try {
            return Math.floorMod(Integer.parseInt(Config.extra.getProperty(key, String.valueOf(fallback))), size);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Height of a cosmetic in steps; the glasses go from the chin to the top of the head. */
    public static int height(Category c) {
        String saved = Config.extra.getProperty("cos." + c.name() + ".y");
        // Versions before 2.2.1 had a height for the glasses only.
        if (saved == null) return c == Category.GLASSES ? number("cos.height", 4, 9) - 4 : 0;
        try {
            return limit(c, Integer.parseInt(saved));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static int limit(Category c, int height) {
        int most = c == Category.GLASSES ? 12 : 10;
        return Math.max(-most, Math.min(most, height));
    }

    public static void move(Category c, int direction) {
        Config.extra.setProperty("cos." + c.name() + ".y", String.valueOf(limit(c, height(c) + direction)));
    }

    public static int color(int option) {
        return switch (option) {
            case 1 -> DARK;
            case 2 -> WHITE;
            case 3 -> RED;
            case 4 -> GOLD;
            default -> Config.rgb();
        };
    }

    /** Set while another player's cosmetics are built; null means our own heights. */
    private static int[] otherHeights;

    private static Boxes squash(Boxes to) {
        double k = AnimeModel.SHORT;
        return (x1, y1, z1, x2, y2, z2, c) -> to.box(x1, y1 * k, z1, x2, y2 * k, z2, c);
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        VertexConsumer buffer = null;
        for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
            boolean own = player == client.player;
            if (player.isInvisible() || own && client.options.getPerspective().isFirstPerson()) continue;
            // Swimming, gliding and sleeping turn the whole model, the boxes would not follow.
            if (player.getPose() != EntityPose.STANDING && player.getPose() != EntityPose.CROUCHING) continue;
            Cloud.Look look = null;
            if (!own) {
                if (!Cloud.enabled() || player.squaredDistanceTo(client.player) > 48 * 48) continue;
                look = Cloud.look(player.getName().getString());
                if (look == null) continue;
            }

            float tick = client.getRenderTickCounter().getTickProgress(false);
            Vec3d feet = player.getLerpedPos(tick).subtract(context.worldState().cameraRenderState.pos);
            double sneak = player.getPose() == EntityPose.CROUCHING ? 0.3 : 0;
            float bodyYaw = MathHelper.lerpAngleDegrees(tick, player.lastBodyYaw, player.bodyYaw);
            float headYaw = MathHelper.lerpAngleDegrees(tick, player.lastHeadYaw, player.headYaw);

            if (buffer == null) buffer = context.consumers().getBuffer(RenderLayers.entityCutoutNoCull(Identifier.of("neko", "textures/white.png")));
            MatrixStack.Entry entry = context.matrices().peek();
            Model head = new Model(buffer, entry, feet.add(0, 1.5 * SCALE * (AnimeModel.of(player) >= 0 ? AnimeModel.SHORT : 1) - sneak, 0), headYaw, player.getPitch(tick));
            Model body = new Model(buffer, entry, feet.add(0, -sneak * 0.7, 0), bodyYaw, 0);

            int character = AnimeModel.of(player);
            if (character >= 0) {
                AnimeModel.use(character);
                Model big = head;
                AnimeModel.head((x1, y1, z1, x2, y2, z2, c) -> big.box(x1 * AnimeModel.HEAD, y1 * AnimeModel.HEAD, z1 * AnimeModel.HEAD,
                        x2 * AnimeModel.HEAD, y2 * AnimeModel.HEAD, z2 * AnimeModel.HEAD, c));
                AnimeModel.body(squash(body));
                float walk = player.limbAnimator.getAnimationProgress(tick);
                double amount = Math.min(1, player.limbAnimator.getAmplitude(tick));
                double swing = Math.cos(walk * 0.6662) * 55 * amount;
                for (int side = -1; side <= 1; side += 2) {
                    // Positive x of the model is the right side of the character.
                    AnimeModel.arm(squash(new Model(buffer, entry, feet.add(0, 1.36 * SCALE * AnimeModel.SHORT - sneak, 0), bodyYaw,
                            AnimeModel.armPitch(player, tick, side > 0))), side);
                    AnimeModel.leg(squash(new Model(buffer, entry, feet.add(0, 0.75 * SCALE * AnimeModel.SHORT - sneak * 0.7, 0), bodyYaw,
                            (float) (-side * swing))), side);
                }
            }
            otherHeights = own ? null : look.heights();
            for (Category category : Category.values()) {
                int item = own ? category.selected() : look.items()[category.ordinal()];
                if (item > 0 && !Gear.is(category) && (!own || Plus.lock(category, item) == null)) {
                    Boxes target = category.onHead ? head : character >= 0 ? squash(body) : body;
                    if (category.onHead && character >= 0) {
                        // Hats and glasses grow together with the doll's head.
                        Model plain = head;
                        double k = AnimeModel.HEAD;
                        target = (x1, y1, z1, x2, y2, z2, c) -> plain.box(x1 * k, y1 * k, z1 * k, x2 * k, y2 * k, z2 * k, c);
                    }
                    build(category, item - 1, target,
                            own ? color(category.colorOption()) : look.colors()[category.ordinal()]);
                }
            }
            otherHeights = null;
        }
    }

    public static void build(Category category, int item, Boxes boxes, int color) {
        int steps = otherHeights != null ? otherHeights[category.ordinal()] : height(category);
        double up = steps * (category == Category.GLASSES ? 0.025 : 0.03);
        Boxes m = (x1, y1, z1, x2, y2, z2, c) -> boxes.box(x1, y1 + up, z1, x2, y2 + up, z2, c);
        switch (category) {
            case HAT -> hat(m, item, color);
            case GLASSES -> glasses(m, item, color);
            case BACK -> back(m, item, color);
            case CAPE -> cape(m, item, color);
            case SHOULDER -> shoulder(m, item, color);
            case SWORD, ARMOR -> {
            }
        }
    }

    private static double time(double speed) {
        return System.currentTimeMillis() % 1_000_000L * speed;
    }

    private static void hat(Boxes m, int item, int color) {
        switch (item) {
            case 17 -> {
                for (int i = 0; i < 28; i++) {
                    double a = Math.PI * 2 * i / 28 + time(0.0012);
                    double x = Math.cos(a) * 0.36;
                    double z = Math.sin(a) * 0.36;
                    double h = 0.66 + Math.sin(a * 3) * 0.04;
                    double r = i % 7 == 0 ? 0.035 : 0.018;
                    m.box(x - r, h - r, z - r, x + r, h + r, z + r, i % 7 == 0 ? WHITE : i % 2 == 0 ? 0x9B6BFF : 0x4FC3FF);
                }
            }
            case 18 -> {
                m.box(-0.29, 0.48, -0.29, 0.29, 0.58, 0.29, DARK);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8;
                    double x = Math.cos(a) * 0.25;
                    double z = Math.sin(a) * 0.25;
                    double tall = i % 2 == 0 ? 0.2 : 0.12;
                    m.box(x - 0.04, 0.58, z - 0.04, x + 0.04, 0.58 + tall * 0.6, z + 0.04, GOLD);
                    m.box(x - 0.022, 0.58 + tall * 0.6, z - 0.022, x + 0.022, 0.58 + tall, z + 0.022, RED);
                }
            }
            case 13 -> {
                m.box(-0.02, 0.5, -0.02, 0.02, 0.7, 0.02, 0x4FA862);
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * 2 * i / 6;
                    double x = Math.cos(a) * 0.09;
                    double z = Math.sin(a) * 0.09;
                    m.box(x - 0.05, 0.7, z - 0.05, x + 0.05, 0.73, z + 0.05, color);
                }
                m.box(-0.045, 0.71, -0.045, 0.045, 0.76, 0.045, GOLD);
            }
            case 14 -> {
                m.box(-0.27, 0.45, -0.27, 0.27, 0.6, 0.27, color);
                m.box(-0.025, 0.6, -0.025, 0.025, 0.72, 0.025, DARK);
                double a = time(0.012);
                for (int i = 1; i <= 5; i++) {
                    for (int side = -1; side <= 1; side += 2) {
                        double x = Math.cos(a) * i * 0.055 * side;
                        double z = Math.sin(a) * i * 0.055 * side;
                        m.box(x - 0.035, 0.72, z - 0.035, x + 0.035, 0.74, z + 0.035, side < 0 ? RED : GOLD);
                    }
                }
            }
            case 15 -> {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    double x = Math.cos(a) * 0.28;
                    double z = Math.sin(a) * 0.28;
                    double tall = i % 2 == 0 ? 0.2 : 0.1;
                    m.box(x - 0.045, 0.5, z - 0.045, x + 0.045, 0.57, z + 0.045, 0x8FD6FF);
                    m.box(x - 0.025, 0.57, z - 0.025, x + 0.025, 0.57 + tall, z + 0.025, 0xD8F4FF);
                }
            }
            case 16 -> {
                m.box(-0.31, 0.5, -0.31, 0.31, 0.58, 0.31, WHITE);
                m.box(-0.31, 0.02, -0.31, 0.31, 0.5, -0.27, WHITE);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.29 - 0.02, 0.02, -0.27, side * 0.29 + 0.02, 0.5, 0.31, WHITE);
                    m.box(side * 0.33 - 0.03, 0.18, -0.08, side * 0.33 + 0.03, 0.34, 0.08, color);
                }
                m.box(-0.29, 0.43, 0.29, 0.29, 0.5, 0.31, color);
            }
            case 0 -> {
                m.box(-0.36, 0.53, -0.36, 0.36, 0.57, 0.36, DARK);
                m.box(-0.23, 0.57, -0.23, 0.23, 0.92, 0.23, DARK);
                m.box(-0.24, 0.58, -0.24, 0.24, 0.66, 0.24, color);
            }
            case 1 -> {
                m.box(-0.28, 0.52, 0.25, 0.28, 0.62, 0.28, color);
                m.box(-0.28, 0.52, -0.28, 0.28, 0.62, -0.25, color);
                m.box(-0.28, 0.52, -0.25, -0.25, 0.62, 0.25, color);
                m.box(0.25, 0.52, -0.25, 0.28, 0.62, 0.25, color);
                double[] at = {-0.28, -0.03, 0.22};
                for (double x : at) {
                    for (double z : at) {
                        if (x != -0.03 || z != -0.03) m.box(x, 0.62, z, x + 0.06, 0.74, z + 0.06, color);
                    }
                }
            }
            case 2 -> {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    double x = Math.cos(a) * 0.27;
                    double z = Math.sin(a) * 0.27;
                    m.box(x - 0.035, 0.72, z - 0.035, x + 0.035, 0.76, z + 0.035, color);
                }
            }
            case 3 -> {
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.18 - 0.08, 0.5, -0.05, side * 0.18 + 0.08, 0.68, 0.05, color);
                    m.box(side * 0.18 - 0.04, 0.68, -0.05, side * 0.18 + 0.04, 0.76, 0.05, color);
                    m.box(side * 0.18 - 0.04, 0.53, 0.05, side * 0.18 + 0.04, 0.65, 0.06, 0xFF9FBF);
                }
            }
            case 4 -> {
                m.box(-0.36, 0.52, -0.36, 0.36, 0.56, 0.36, color);
                for (int i = 0; i < 6; i++) {
                    double r = 0.24 - i * 0.038;
                    m.box(-r, 0.56 + i * 0.09, -r - i * 0.02, r, 0.65 + i * 0.09, r - i * 0.02, color);
                }
                m.box(-0.05, 0.7, 0.19, 0.05, 0.78, 0.21, GOLD);
            }
            case 5 -> {
                m.box(-0.27, 0.45, -0.27, 0.27, 0.6, 0.27, color);
                m.box(-0.2, 0.46, 0.27, 0.2, 0.5, 0.45, color);
                m.box(-0.04, 0.6, -0.04, 0.04, 0.63, 0.04, WHITE);
            }
            case 6 -> {
                m.box(-0.42, 0.5, -0.38, 0.42, 0.54, 0.38, BROWN);
                m.box(-0.45, 0.54, -0.3, -0.38, 0.6, 0.3, BROWN);
                m.box(0.38, 0.54, -0.3, 0.45, 0.6, 0.3, BROWN);
                m.box(-0.22, 0.54, -0.24, 0.22, 0.78, 0.24, BROWN);
                m.box(-0.23, 0.55, -0.25, 0.23, 0.61, 0.25, color);
            }
            case 7 -> {
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.2 - 0.06, 0.5, 0.02, side * 0.2 + 0.06, 0.6, 0.14, color);
                    m.box(side * 0.27 - 0.045, 0.6, 0.04, side * 0.27 + 0.045, 0.69, 0.13, color);
                    m.box(side * 0.31 - 0.028, 0.69, 0.06, side * 0.31 + 0.028, 0.78, 0.115, WHITE);
                }
            }
            case 8 -> {
                m.box(-0.29, 0.48, -0.29, 0.29, 0.57, 0.29, WHITE);
                for (int i = 0; i < 4; i++) {
                    double r = 0.23 - i * 0.045;
                    m.box(-r + i * 0.05, 0.57 + i * 0.08, -r, r + i * 0.05, 0.65 + i * 0.08, r, RED);
                }
                m.box(0.21, 0.82, -0.06, 0.33, 0.94, 0.06, WHITE);
            }
            case 10 -> {
                for (int i = 0; i < 7; i++) {
                    double r = 0.52 - i * 0.075;
                    m.box(-r, 0.53 + i * 0.04, -r, r, 0.57 + i * 0.04, r, i % 2 == 0 ? color : fade(color, 0.8));
                }
            }
            case 11 -> {
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI * 2 * i / 16;
                    double x = Math.cos(a) * 0.29;
                    double z = Math.sin(a) * 0.29;
                    m.box(x - 0.055, 0.45, z - 0.055, x + 0.055, 0.52, z + 0.055, 0x4FA862);
                    if (i % 2 == 0) {
                        m.box(x - 0.04, 0.52, z - 0.04, x + 0.04, 0.57, z + 0.04, i % 4 == 0 ? color : WHITE);
                        m.box(x - 0.015, 0.57, z - 0.015, x + 0.015, 0.59, z + 0.015, GOLD);
                    }
                }
            }
            case 12 -> {
                m.box(-0.29, 0.44, -0.29, 0.29, 0.6, 0.29, 0x6FCB6B);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.17 - 0.09, 0.6, 0.06, side * 0.17 + 0.09, 0.74, 0.24, 0x6FCB6B);
                    m.box(side * 0.17 - 0.06, 0.62, 0.24, side * 0.17 + 0.06, 0.72, 0.245, WHITE);
                    m.box(side * 0.17 - 0.03, 0.64, 0.245, side * 0.17 + 0.03, 0.7, 0.25, DARK);
                }
            }
            default -> {
                m.box(-0.3, 0.5, -0.04, 0.3, 0.56, 0.04, DARK);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 0.29 - 0.025, 0.3, -0.04, side * 0.29 + 0.025, 0.54, 0.04, DARK);
                    m.box(side * 0.33 - 0.05, 0.12, -0.11, side * 0.33 + 0.05, 0.36, 0.11, color);
                }
            }
        }
    }

    private static void glasses(Boxes m, int item, int color) {
        // Middle of the eyes; build() moves it by the chosen height.
        double y = 0.225;
        if (item == 9) {
            double pulse = (Math.sin(time(0.004)) + 1) / 2;
            m.box(-0.29, y - 0.04, 0.285, 0.29, y + 0.06, 0.3, DARK);
            m.box(-0.26, y - 0.015, 0.3, 0.26, y + 0.035, 0.304, pulse > 0.5 ? 0xFF7FD0 : 0xC77BFF);
            for (int side = -1; side <= 1; side += 2) {
                m.box(side * 0.295 - 0.015, y - 0.02, -0.02, side * 0.295 + 0.015, y + 0.04, 0.3, DARK);
                m.box(side * 0.2 - 0.05, y + 0.06, 0.285, side * 0.2 + 0.05, y + 0.11, 0.3, color);
                m.box(side * 0.22 - 0.025, y + 0.11, 0.285, side * 0.22 + 0.025, y + 0.15, 0.3, color);
            }
            return;
        }
        if (item == 7) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    double x = side * 0.125 + Math.cos(a) * 0.08;
                    double dy = y + Math.sin(a) * 0.065;
                    m.box(x - 0.017, dy - 0.015, 0.285, x + 0.017, dy + 0.015, 0.3, color);
                }
                m.box(side * 0.285 - 0.01, y, -0.02, side * 0.285 + 0.01, y + 0.025, 0.3, color);
            }
            m.box(-0.045, y + 0.015, 0.285, 0.045, y + 0.03, 0.3, color);
            return;
        }
        if (item == 8) {
            m.box(-0.29, y + 0.035, 0.285, 0.29, y + 0.065, 0.3, DARK);
            double scan = Math.sin(time(0.003)) * 0.21;
            for (int side = -1; side <= 1; side += 2) {
                m.box(side * 0.13 - 0.11, y - 0.03, 0.286, side * 0.13 + 0.11, y + 0.035, 0.296, color);
                m.box(side * 0.295 - 0.02, y - 0.04, -0.02, side * 0.295 + 0.02, y + 0.07, 0.29, DARK);
            }
            m.box(scan - 0.03, y - 0.028, 0.296, scan + 0.03, y + 0.033, 0.303, WHITE);
            return;
        }
        if (item == 3) {
            m.box(-0.27, y - 0.045, 0.285, 0.27, y + 0.055, 0.3, color);
            m.box(-0.25, y - 0.005, 0.3, 0.25, y + 0.015, 0.305, WHITE);
            for (int side = -1; side <= 1; side += 2) m.box(side * 0.285 - 0.01, y - 0.02, -0.02, side * 0.285 + 0.01, y + 0.04, 0.3, color);
            return;
        }
        if (item == 5) {
            m.box(-0.28, y + 0.03, 0.285, 0.28, y + 0.06, 0.3, DARK);
            for (int side = -1; side <= 1; side += 2) {
                m.box(side * 0.14 - 0.1, y - 0.01, 0.285, side * 0.14 + 0.1, y + 0.03, 0.3, DARK);
                m.box(side * 0.14 - 0.07, y - 0.05, 0.285, side * 0.14 + 0.07, y - 0.01, 0.3, DARK);
                m.box(side * 0.14 - 0.06, y + 0.005, 0.3, side * 0.14 - 0.03, y + 0.025, 0.303, WHITE);
            }
            return;
        }
        if (item == 6) {
            for (int side = -1; side <= 1; side += 2) {
                double x = side * 0.125;
                m.box(x - 0.09, y, 0.285, x - 0.01, y + 0.06, 0.3, color);
                m.box(x + 0.01, y, 0.285, x + 0.09, y + 0.06, 0.3, color);
                m.box(x - 0.07, y - 0.035, 0.285, x + 0.07, y, 0.3, color);
                m.box(x - 0.035, y - 0.065, 0.285, x + 0.035, y - 0.035, 0.3, color);
                m.box(side * 0.285 - 0.01, y + 0.02, -0.02, side * 0.285 + 0.01, y + 0.05, 0.3, color);
            }
            m.box(-0.035, y + 0.02, 0.285, 0.035, y + 0.045, 0.3, color);
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            if (item == 2 && side < 0) continue;
            double x = side * 0.12;
            if (item == 1) {
                m.box(x - 0.09, y - 0.055, 0.285, x + 0.09, y + 0.055, 0.3, color);
                m.box(x - 0.065, y + 0.015, 0.3, x - 0.02, y + 0.035, 0.302, WHITE);
            } else {
                m.box(x - 0.09, y + 0.04, 0.285, x + 0.09, y + 0.06, 0.3, color);
                m.box(x - 0.09, y - 0.06, 0.285, x + 0.09, y - 0.04, 0.3, color);
                m.box(x - 0.09, y - 0.04, 0.285, x - 0.07, y + 0.04, 0.3, color);
                m.box(x + 0.07, y - 0.04, 0.285, x + 0.09, y + 0.04, 0.3, color);
                if (item == 4) m.box(x - 0.07, y - 0.04, 0.285, x + 0.07, y + 0.04, 0.29, side < 0 ? 0x3A7BFF : RED);
            }
            if (item == 2) {
                m.box(x + 0.08, y - 0.22, 0.285, x + 0.095, y - 0.05, 0.3, GOLD);
            } else {
                // Temple from the lens back to the ear.
                m.box(side * 0.285 - 0.01, y + 0.02, -0.02, side * 0.285 + 0.01, y + 0.05, 0.3, color);
                m.box(side * 0.245 - 0.045, y + 0.02, 0.285, side * 0.245 + 0.045, y + 0.05, 0.3, color);
            }
        }
        if (item != 2) m.box(-0.035, y + 0.02, 0.285, 0.035, y + 0.045, 0.3, color);
    }

    private static void back(Boxes m, int item, int color) {
        switch (item) {
            case 12, 13 -> {
                double flap = 1 + Math.sin(time(0.004));
                int[] shades = item == 12 ? new int[]{WHITE, 0xF3C4FF, 0xC77BFF, 0x8E5BFF}
                        : new int[]{0xFFE08A, 0xFFB02E, 0xF2611D, 0xC22A1E};
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 8; i++) {
                        double from = side * (0.06 + i * 0.11);
                        double to = side * (0.06 + (i + 1) * 0.11);
                        double z = -0.18 - i * 0.04 * flap;
                        double top = 1.38 + Math.sin((i + 1) / 9.0 * Math.PI) * 0.42;
                        for (int part = 0; part < 4; part++) {
                            double high = top - part * 0.14;
                            double low = high - 0.14 - (part == 3 ? 0.08 + (i % 2) * 0.1 : 0);
                            m.box(Math.min(from, to), low, z - 0.025 - part * 0.002, Math.max(from, to), high, z, shades[part]);
                        }
                    }
                }
            }
            case 8 -> {
                double pulse = Math.sin(time(0.004)) * 0.04;
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 5; i++) {
                        double x = side * (0.14 + i * 0.13);
                        double y = 1.22 + i * (0.11 + pulse) - i * i * 0.012;
                        m.box(x - 0.022, y - 0.3 + i * 0.03, -0.24, x + 0.022, y + 0.2, -0.21, color);
                        m.box(x - 0.008, y - 0.24 + i * 0.03, -0.245, x + 0.008, y + 0.14, -0.24, WHITE);
                    }
                }
            }
            case 9 -> {
                m.box(-0.16, 0.86, -0.3, 0.08, 1.34, -0.15, BROWN);
                m.box(-0.17, 1.24, -0.31, 0.09, 1.28, -0.14, GOLD);
                for (int i = 0; i < 3; i++) {
                    double x = -0.12 + i * 0.08;
                    m.box(x - 0.012, 1.34, -0.23, x + 0.012, 1.52 + i % 2 * 0.05, -0.206, 0xD9C7A0);
                    m.box(x - 0.035, 1.48 + i % 2 * 0.05, -0.225, x + 0.035, 1.58 + i % 2 * 0.05, -0.211, color);
                }
            }
            case 10 -> {
                for (int i = 0; i < 20; i++) {
                    double a = Math.PI * 2 * i / 20 + time(0.001);
                    double x = Math.cos(a) * 0.42;
                    double y = 1.15 + Math.sin(a) * 0.42;
                    double r = i % 5 == 0 ? 0.045 : 0.025;
                    m.box(x - r, y - r, -0.34, x + r, y + r, -0.34 + r * 2, i % 5 == 0 ? WHITE : color);
                }
            }
            case 11 -> {
                for (int i = 0; i < 6; i++) {
                    m.box(-0.025, 0.95 + i * 0.07, -0.2 - (5 - i) * 0.05, 0.025, 1.02 + i * 0.07, -0.15, color);
                }
            }
            case 0 -> {
                m.box(-0.22, 0.82, -0.36, 0.22, 1.38, -0.14, color);
                m.box(-0.23, 1.28, -0.38, 0.23, 1.41, -0.14, DARK);
                m.box(-0.15, 0.88, -0.42, 0.15, 1.08, -0.36, DARK);
                m.box(-0.03, 1.22, -0.40, 0.03, 1.3, -0.38, GOLD);
            }
            case 1, 2 -> {
                double flap = 1 + Math.sin(time(0.004));
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 6; i++) {
                        double from = side * (0.06 + i * 0.13);
                        double to = side * (0.06 + (i + 1) * 0.13);
                        double z = -0.18 - i * 0.045 * flap;
                        double top = 1.4 + Math.min(i, 3) * 0.09;
                        double bottom = 0.95 + i * 0.08 - (i % 2) * 0.1;
                        if (item == 1) {
                            m.box(Math.min(from, to), bottom, z - 0.03, Math.max(from, to), top, z, color);
                        } else {
                            m.box(Math.min(from, to), top - 0.07, z - 0.04, Math.max(from, to), top, z, DARK);
                            if (i % 2 == 0) m.box(Math.min(from, to) + 0.04, bottom - 0.1, z - 0.03, Math.max(from, to) - 0.04, top, z, DARK);
                            m.box(Math.min(from, to), bottom + 0.1, z - 0.02, Math.max(from, to), top - 0.07, z - 0.01, color);
                        }
                    }
                }
            }
            case 3 -> {
                for (int i = 0; i < 10; i++) {
                    double x = -0.3 + i * 0.065;
                    double y = 0.78 + i * 0.085;
                    int part = i < 7 ? color : i == 7 ? GOLD : DARK;
                    double r = i == 7 ? 0.075 : 0.045;
                    m.box(x - r, y - r, -0.22, x + r, y + r, -0.15, part);
                }
            }
            case 4 -> {
                double flame = 0.08 + Math.abs(Math.sin(time(0.02))) * 0.1;
                for (int side = -1; side <= 1; side += 2) {
                    double x = side * 0.13;
                    m.box(x - 0.09, 0.9, -0.34, x + 0.09, 1.36, -0.15, color);
                    m.box(x - 0.06, 1.36, -0.31, x + 0.06, 1.42, -0.18, DARK);
                    m.box(x - 0.06, 0.84, -0.31, x + 0.06, 0.9, -0.18, DARK);
                    m.box(x - 0.04, 0.84 - flame, -0.28, x + 0.04, 0.84, -0.2, 0xF28B30);
                }
            }
            case 6 -> {
                double flap = 0.6 + Math.sin(time(0.006)) * 0.4;
                double[][] wing = {{0.05, 0.22, 1.2, 1.5}, {0.22, 0.4, 1.28, 1.66}, {0.4, 0.56, 1.34, 1.72},
                        {0.05, 0.2, 0.9, 1.18}, {0.2, 0.36, 0.78, 1.12}};
                for (int side = -1; side <= 1; side += 2) {
                    for (double[] w : wing) {
                        double z = -0.17 - w[1] * 0.45 * flap;
                        m.box(Math.min(side * w[0], side * w[1]), w[2], z - 0.02, Math.max(side * w[0], side * w[1]), w[3], z, color);
                        double mid = side * (w[0] + w[1]) / 2;
                        m.box(mid - 0.025, (w[2] + w[3]) / 2 - 0.035, z - 0.025, mid + 0.025, (w[2] + w[3]) / 2 + 0.035, z - 0.02, WHITE);
                    }
                }
            }
            case 7 -> {
                double sway = Math.sin(time(0.003)) * 0.1;
                for (int i = 0; i < 7; i++) {
                    double r = 0.06 + Math.sin((i + 1) / 8.0 * Math.PI) * 0.07;
                    double x = sway * i / 6;
                    double y = 0.74 + i * i * 0.012;
                    double z = -0.19 - i * 0.085;
                    m.box(x - r, y - r, z - r, x + r, y + r, z + r, i > 4 ? WHITE : color);
                }
            }
            default -> {
                m.box(-0.26, 0.92, -0.22, 0.26, 1.4, -0.15, color);
                m.box(-0.18, 0.82, -0.22, 0.18, 0.92, -0.15, color);
                m.box(-0.04, 0.95, -0.25, 0.04, 1.34, -0.22, GOLD);
                m.box(-0.19, 1.14, -0.25, 0.19, 1.22, -0.22, GOLD);
            }
        }
    }

    private static void cape(Boxes m, int item, int color) {
        // The faster the player runs, the more the cape lifts.
        double lift = 0.008 + Math.min(Effects.speed / 6, 1) * 0.07;
        for (int i = 0; i < 8; i++) {
            double top = 1.42 - i * 0.11;
            double bottom = top - 0.115;
            double z = -0.16 - i * lift;
            double wave = item == 4 ? Math.sin(time(0.006) - i * 0.8) * 0.025 * i / 4 : 0;
            z += wave;
            switch (item) {
                case 1 -> {
                    m.box(-0.26, bottom, z - 0.025, -0.06, top, z, color);
                    m.box(-0.06, bottom, z - 0.025, 0.06, top, z, WHITE);
                    m.box(0.06, bottom, z - 0.025, 0.26, top, z, color);
                }
                case 2 -> m.box(-0.26, bottom, z - 0.025, 0.26, top, z, fade(color, 1 - i * 0.1));
                case 3 -> {
                    if (i < 6) m.box(-0.26, bottom, z - 0.025, 0.26, top, z, color);
                    else {
                        for (int k = 0; k < 4; k++) {
                            if ((k + i) % 2 == 0) m.box(-0.26 + k * 0.13, bottom, z - 0.025, -0.13 + k * 0.13, top, z, color);
                        }
                    }
                }
                case 4 -> m.box(-0.26, bottom, z - 0.025, 0.26, top, z, i < 3 ? WHITE : i < 5 ? color : DARK);
                default -> m.box(-0.26, bottom, z - 0.025, 0.26, top, z, color);
            }
        }
    }

    private static int fade(int color, double k) {
        return (int) ((color >> 16 & 255) * k) << 16 | (int) ((color >> 8 & 255) * k) << 8 | (int) ((color & 255) * k);
    }

    private static void shoulder(Boxes m, int item, int color) {
        double bob = Math.sin(time(0.005)) * 0.03;
        switch (item) {
            case 8 -> {
                double y = 1.52 + bob;
                m.box(0.27, y, -0.12, 0.43, y + 0.13, 0.08, color);
                m.box(0.28, y + 0.1, 0.04, 0.42, y + 0.23, 0.17, color);
                m.box(0.3, y + 0.23, 0.06, 0.32, y + 0.29, 0.09, GOLD);
                m.box(0.38, y + 0.23, 0.06, 0.4, y + 0.29, 0.09, GOLD);
                m.box(0.3, y + 0.17, 0.17, 0.325, y + 0.195, 0.175, RED);
                m.box(0.375, y + 0.17, 0.17, 0.4, y + 0.195, 0.175, RED);
                double wing = Math.sin(time(0.012)) * 0.06;
                m.box(0.14, y + 0.08 + wing, -0.08, 0.27, y + 0.16 + wing, -0.04, DARK);
                m.box(0.43, y + 0.08 + wing, -0.08, 0.56, y + 0.16 + wing, -0.04, DARK);
                m.box(0.32, y + 0.02, -0.28, 0.38, y + 0.07, -0.12, color);
            }
            case 6 -> {
                m.box(0.27, 1.5, -0.14, 0.41, 1.62, 0.08, 0xE8833A);
                m.box(0.26, 1.6, 0.0, 0.42, 1.73, 0.13, 0xE8833A);
                m.box(0.30, 1.6, 0.13, 0.38, 1.65, 0.19, WHITE);
                m.box(0.32, 1.645, 0.19, 0.36, 1.67, 0.2, DARK);
                for (int ear = 0; ear < 2; ear++) m.box(0.26 + ear * 0.11, 1.73, 0.02, 0.31 + ear * 0.11, 1.8, 0.07, 0xE8833A);
                m.box(0.29, 1.68, 0.13, 0.315, 1.705, 0.135, DARK);
                m.box(0.365, 1.68, 0.13, 0.39, 1.705, 0.135, DARK);
                m.box(0.31, 1.52, -0.3, 0.37, 1.6 + bob, -0.14, 0xE8833A);
                m.box(0.31, 1.54, -0.36, 0.37, 1.6 + bob, -0.3, WHITE);
            }
            case 7 -> {
                m.box(0.26, 1.5, -0.1, 0.44, 1.62, 0.1, 0x6FCB6B);
                for (int eye = 0; eye < 2; eye++) {
                    double x = 0.27 + eye * 0.1;
                    m.box(x, 1.62, 0.02, x + 0.06, 1.68, 0.09, 0x6FCB6B);
                    m.box(x + 0.02, 1.635, 0.09, x + 0.045, 1.665, 0.095, DARK);
                }
                m.box(0.3, 1.52, 0.1, 0.4, 1.57 + Math.max(0, bob), 0.105, color);
            }
            case 0 -> {
                m.box(0.27, 1.5, -0.08, 0.41, 1.66, 0.06, color);
                m.box(0.28, 1.66, -0.03, 0.40, 1.77, 0.09, color);
                m.box(0.32, 1.69, 0.09, 0.36, 1.73, 0.15, GOLD);
                m.box(0.29, 1.73, 0.09, 0.31, 1.75, 0.095, DARK);
                m.box(0.37, 1.73, 0.09, 0.39, 1.75, 0.095, DARK);
                m.box(0.31, 1.46, -0.16, 0.37, 1.54, -0.08, DARK);
            }
            case 1 -> {
                double y = 1.85 + bob;
                m.box(0.48, y, -0.08, 0.64, y + 0.12, 0.08, color);
                m.box(0.53, y + 0.03, 0.08, 0.59, y + 0.09, 0.095, RED);
                m.box(0.43, y + 0.14, -0.02, 0.69, y + 0.155, 0.02, DARK);
            }
            case 2 -> {
                m.box(0.26, 1.5, -0.14, 0.42, 1.62, 0.06, color);
                m.box(0.27, 1.6, 0.0, 0.41, 1.73, 0.13, color);
                m.box(0.27, 1.73, 0.03, 0.31, 1.78, 0.07, color);
                m.box(0.37, 1.73, 0.03, 0.41, 1.78, 0.07, color);
                m.box(0.29, 1.67, 0.13, 0.32, 1.695, 0.135, DARK);
                m.box(0.36, 1.67, 0.13, 0.39, 1.695, 0.135, DARK);
                m.box(0.32, 1.5, -0.2, 0.36, 1.74 + bob, -0.14, color);
            }
            case 3 -> {
                double y = 1.72 + bob * 2;
                m.box(0.47, y, -0.08, 0.65, y + 0.18, 0.08, WHITE);
                for (int k = 0; k < 3; k++) m.box(0.47 + k * 0.07, y - 0.05, -0.08, 0.51 + k * 0.07, y, 0.08, WHITE);
                m.box(0.50, y + 0.09, 0.08, 0.54, y + 0.14, 0.085, DARK);
                m.box(0.58, y + 0.09, 0.08, 0.62, y + 0.14, 0.085, DARK);
            }
            case 5 -> {
                m.box(0.27, 1.5, -0.16, 0.41, 1.59, 0.08, 0xFFB3C7);
                m.box(0.25, 1.52, 0.06, 0.43, 1.66, 0.18, 0xFFB3C7);
                for (int i = 0; i < 3; i++) {
                    m.box(0.21, 1.54 + i * 0.045, 0.08 - i * 0.01, 0.25, 1.56 + i * 0.045, 0.11 - i * 0.01, color);
                    m.box(0.43, 1.54 + i * 0.045, 0.08 - i * 0.01, 0.47, 1.56 + i * 0.045, 0.11 - i * 0.01, color);
                }
                m.box(0.29, 1.6, 0.18, 0.31, 1.625, 0.184, DARK);
                m.box(0.37, 1.6, 0.18, 0.39, 1.625, 0.184, DARK);
                m.box(0.31, 1.5, -0.26 - bob, 0.37, 1.55, -0.16, 0xFF8FAE);
            }
            default -> {
                double y = 1.8 + bob * 2;
                double r = 0.07;
                m.box(0.55 - r, y - r, -r, 0.55 + r, y + r, r, color);
                for (int i = 0; i < 3; i++) {
                    double a = time(0.004) + i * Math.PI * 2 / 3;
                    double x = 0.55 + Math.cos(a) * 0.15;
                    double z = Math.sin(a) * 0.15;
                    m.box(x - 0.02, y - 0.02, z - 0.02, x + 0.02, y + 0.02, z + 0.02, WHITE);
                }
            }
        }
    }

    /** Draws the boxes of a body part in the world. */
    record Model(VertexConsumer buffer, MatrixStack.Entry entry, Vec3d pivot, float yaw, float pitch) implements Boxes {
        @Override
        public void box(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
            double[][] p = {
                    {x1, y1, z1}, {x2, y1, z1}, {x2, y2, z1}, {x1, y2, z1},
                    {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2}
            };
            // Each face gets its own shade, otherwise the box looks flat.
            face(p, 0, 1, 2, 3, color, 0.75);
            face(p, 5, 4, 7, 6, color, 0.9);
            face(p, 4, 0, 3, 7, color, 0.65);
            face(p, 1, 5, 6, 2, color, 0.65);
            face(p, 3, 2, 6, 7, color, 1.0);
            face(p, 4, 5, 1, 0, color, 0.5);
        }

        private void face(double[][] p, int a, int b, int c, int d, int color, double shade) {
            int argb = 0xFF000000 | fade(color, shade);
            double low = Math.min(p[a][1], Math.min(p[b][1], p[c][1]));
            double high = Math.max(p[a][1], Math.max(p[b][1], p[c][1]));
            for (int i : new int[]{a, b, c, d}) {
                // The sides get darker towards the bottom, which gives the shape some volume.
                boolean bottom = high > low && p[i][1] == low;
                vertex(p[i], bottom ? 0xFF000000 | fade(argb, 0.82) : argb);
            }
        }

        private void vertex(double[] local, int color) {
            double tilt = Math.toRadians(pitch);
            double lx = local[0] * SCALE;
            double ly = local[1] * SCALE;
            double lz = local[2] * SCALE;
            double y = ly * Math.cos(tilt) - lz * Math.sin(tilt);
            double z = ly * Math.sin(tilt) + lz * Math.cos(tilt);
            double turn = Math.toRadians(yaw);
            double wx = pivot.x - Math.cos(turn) * lx - Math.sin(turn) * z;
            double wz = pivot.z - Math.sin(turn) * lx + Math.cos(turn) * z;
            buffer.vertex(entry, (float) wx, (float) (pivot.y + y), (float) wz).color(color).texture(0.5f, 0.5f)
                    .overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(entry, 0, 1, 0);
        }
    }
}
