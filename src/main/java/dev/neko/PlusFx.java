package dev.neko;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Deque;

/** The toys of the Neko+ tab: aura, magic steps and hit sounds. */
final class PlusFx {
    private static int step;
    private static double lastX, lastZ;

    /** One mark of the magic steps. */
    private record Mark(double x, double y, double z, long born) {}

    private static final Deque<Mark> MARKS = new ArrayDeque<>();
    private static final long LIFE = 1800;

    static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        steps(client, context);
        if (!Module.AURA.active() || client.options.getPerspective().isFirstPerson() || client.player.isInvisible()) return;
        float tick = client.getRenderTickCounter().getTickProgress(false);
        Vec3d feet = client.player.getLerpedPos(tick).subtract(context.worldState().cameraRenderState.pos);
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.entityCutoutNoCull(Identifier.of("neko", "textures/white.png")));
        MatrixStack.Entry entry = context.matrices().peek();
        Cosmetics.Boxes m = new Cosmetics.Model(buffer, entry, feet, 0, 0);
        double time = System.currentTimeMillis() % 1_000_000 / 1000.0;
        int kind = Module.AURA.setting(0);
        boolean rainbow = Module.AURA.setting(1) == 1;
        for (int i = 0; i < 18; i++) {
            int color = rainbow ? java.awt.Color.HSBtoRGB((float) (time * 0.2 + i / 18.0), 0.55f, 1f) & 0xFFFFFF : Config.rgb();
            double a = time * (kind == 2 ? 2.6 : 1.2) + i * Math.PI * 2 / (kind == 2 ? 6 : 18);
            double radius = kind == 2 ? 0.8 : 0.72 + Math.sin(time * 2 + i) * 0.1;
            // Stars and hearts drift upwards, orbits stay on three tilted rings.
            double y = kind == 2 ? 0.45 + i / 6 * 0.55 + Math.sin(a) * 0.18 : (time * 0.45 + i * 0.137) % 2.1;
            double x = Math.cos(a) * radius, z = Math.sin(a) * radius;
            double s = kind == 2 ? 0.035 - i / 6 * 0.004 : 0.022;
            if (kind == 1) {
                heart(m, x, y, z, s, color);
            } else if (kind == 0) {
                double r = s * (1 + 0.5 * Math.sin(time * 6 + i * 2));
                m.box(x - r * 3, y - r / 3, z - r / 3, x + r * 3, y + r / 3, z + r / 3, color);
                m.box(x - r / 3, y - r * 3, z - r / 3, x + r / 3, y + r * 3, z + r / 3, color);
                m.box(x - r, y - r, z - r, x + r, y + r, z + r, 0xFFFFFF);
            } else {
                m.box(x - s, y - s, z - s, x + s, y + s, z + s, color);
            }
        }
    }

    /** Our own shapes instead of the game's particles: particle settings and other mods can't hide them. */
    private static void steps(MinecraftClient client, WorldRenderContext context) {
        if (MARKS.isEmpty()) return;
        long now = System.currentTimeMillis();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.entityCutoutNoCull(Identifier.of("neko", "textures/white.png")));
        MatrixStack.Entry entry = context.matrices().peek();
        int kind = Module.STEPS.setting(0);
        for (Mark mark : MARKS) {
            double age = (now - mark.born) / (double) LIFE;
            if (age >= 1) continue;
            Vec3d at = new Vec3d(mark.x, mark.y + 0.15 + age * 0.7, mark.z).subtract(context.worldState().cameraRenderState.pos);
            // Turned towards the player, so the shape is never seen edge on.
            Cosmetics.Boxes m = new Cosmetics.Model(buffer, entry, at, client.player.getYaw(), 0);
            double s = 0.045 * (1 - age * age);
            switch (kind) {
                case 0 -> heart(m, 0, 0, 0, s, 0xFF5C8A);
                case 1 -> {
                    m.box(-s * 3, -s / 3, -s / 3, s * 3, s / 3, s / 3, 0xFFE36E);
                    m.box(-s / 3, -s * 3, -s / 3, s / 3, s * 3, s / 3, 0xFFE36E);
                    m.box(-s, -s, -s / 2, s, s, s / 2, 0xFFFFFF);
                }
                case 2 -> {
                    m.box(-s * 2, -s * 2, -s / 2, 0, -s / 2, s / 2, 0x8AB4FF);
                    m.box(-s / 2, -s, -s / 2, 0, s * 3, s / 2, 0x8AB4FF);
                    m.box(0, s * 1.8, -s / 2, s * 1.8, s * 3, s / 2, 0x8AB4FF);
                }
                case 3 -> {
                    m.box(-s, -s * 2, -s / 3, s, s * 2, s / 3, 0xFFB3D1);
                    m.box(-s * 2, -s, -s / 3, s * 2, s, s / 3, 0xFFB3D1);
                    m.box(-s / 2, -s / 2, -s / 2, s / 2, s / 2, s / 2, 0xFFE36E);
                }
                default -> {
                    m.box(-s, -s, -s, s, s, s, 0x4FE8F0);
                    m.box(-s / 2, s, -s / 2, s / 2, s * 3, s / 2, 0x9FF7FF);
                }
            }
        }
    }

    private static void heart(Cosmetics.Boxes m, double x, double y, double z, double s, int color) {
        m.box(x - s * 2, y, z - s / 2, x - s / 2, y + s * 1.5, z + s / 2, color);
        m.box(x + s / 2, y, z - s / 2, x + s * 2, y + s * 1.5, z + s / 2, color);
        m.box(x - s * 2, y - s, z - s / 2, x + s * 2, y, z + s / 2, color);
        m.box(x - s, y - s * 2, z - s / 2, x + s, y - s, z + s / 2, color);
        m.box(x - s / 3, y - s * 3, z - s / 2, x + s / 3, y - s * 2, z + s / 2, color);
    }

    static void tick(MinecraftClient client) {
        long now = System.currentTimeMillis();
        while (!MARKS.isEmpty() && now - MARKS.peekFirst().born > LIFE) MARKS.removeFirst();
        if (client.world == null || client.player == null || !Module.STEPS.active()) {
            MARKS.clear();
            return;
        }
        if (client.isPaused() || !client.player.isOnGround()) return;
        double x = client.player.getX(), y = client.player.getY(), z = client.player.getZ();
        // Measured by the distance walked, one mark about every half block, left and right in turn.
        double dx = x - lastX, dz = z - lastZ;
        if (dx * dx + dz * dz < 0.36) return;
        lastX = x;
        lastZ = z;
        double side = (step++ % 2 == 0 ? 0.18 : -0.18);
        double yaw = Math.toRadians(client.player.getYaw());
        MARKS.addLast(new Mark(x + Math.cos(yaw) * side, y, z + Math.sin(yaw) * side, now));
    }

    private static LivingEntity watched;
    private static float health;
    private static float dealt;
    private static long dealtAt;
    private static int kills, deaths, streak;
    private static long streakAt;

    /** Damage numbers by the crosshair and the banner of a kill streak. */
    static void hud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        long now = System.currentTimeMillis();
        int cx = context.getScaledWindowWidth() / 2, cy = context.getScaledWindowHeight() / 2;
        LivingEntity target = Effects.target(client);
        if (target != watched) {
            watched = target;
            health = target == null ? 0 : target.getHealth();
        } else if (target != null) {
            float left = target.getHealth();
            if (left < health - 0.05f && now - Effects.hitTime < 1000) {
                dealt = health - left;
                dealtAt = now;
            }
            health = left;
        }
        if (Module.DAMAGE.active() && now - dealtAt < 900) {
            float age = (now - dealtAt) / 900f;
            int alpha = (int) (255 * Math.min(1, (1 - age) * 2));
            Ui.text(context, "-" + String.format(java.util.Locale.ROOT, "%.1f", dealt / 2) + " сердца",
                    cx + 10, cy - 8 - (int) (age * 18), Math.max(8, alpha) << 24 | 0xFF6B7A);
        }
        if (Session.deaths != deaths) streak = 0;
        if (Session.kills > kills) {
            streak += Session.kills - kills;
            streakAt = now;
        }
        kills = Session.kills;
        deaths = Session.deaths;
        if (Module.STREAK.active() && streak > 0 && now - streakAt < 2500) {
            String[] names = {"Убийство", "Двойное!", "Тройное!", "Ультра!", "Рампейдж!"};
            float in = Math.min(1, (now - streakAt) / 180f);
            String text = names[Math.min(streak, names.length) - 1] + "  x" + streak;
            int w = Ui.width(text) + 24;
            int y = context.getScaledWindowHeight() / 4 - (int) ((1 - in) * 10);
            Ui.round(context, cx - w / 2f, y, w, 19, 9, Hud.back());
            Ui.round(context, cx - w / 2f + 6, y + 16, (w - 12) * (1 - (now - streakAt) / 2500f), 1.5f, 1, Config.accent());
            Ui.centered(context, text, cx, y + 5, Config.accent());
        }
    }

    static void hit() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.HIT_SOUND.active() || client.player == null) return;
        SoundEvent sound = switch (Module.HIT_SOUND.setting(0)) {
            case 1 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 2 -> SoundEvents.ENTITY_ITEM_PICKUP;
            case 3 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            default -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
        };
        // Straight to the sound manager: the player's own playSound stays silent on the client.
        client.getSoundManager().play(PositionedSoundInstance.ui(sound, 1.2f + (float) Math.random() * 0.4f, 1f));
    }
}
