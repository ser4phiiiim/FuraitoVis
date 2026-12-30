package dev.neko;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** The toys of the Neko+ tab: aura, magic steps and hit sounds. */
final class PlusFx {
    private static int step;

    static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.AURA.active() || client.player == null || client.options.getPerspective().isFirstPerson()
                || client.player.isInvisible()) return;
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
                // A heart out of pixels.
                m.box(x - s * 2, y, z - s / 2, x - s / 2, y + s * 1.5, z + s / 2, color);
                m.box(x + s / 2, y, z - s / 2, x + s * 2, y + s * 1.5, z + s / 2, color);
                m.box(x - s * 2, y - s, z - s / 2, x + s * 2, y, z + s / 2, color);
                m.box(x - s, y - s * 2, z - s / 2, x + s, y - s, z + s / 2, color);
                m.box(x - s / 3, y - s * 3, z - s / 2, x + s / 3, y - s * 2, z + s / 2, color);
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

    static void tick(MinecraftClient client) {
        if (!Module.STEPS.active() || client.world == null || client.player == null || client.isPaused()) return;
        Vec3d v = client.player.getVelocity();
        if (!client.player.isOnGround() || v.x * v.x + v.z * v.z < 0.002 || ++step % 3 != 0) return;
        SimpleParticleType type = new SimpleParticleType[]{ParticleTypes.HEART, ParticleTypes.END_ROD,
                ParticleTypes.NOTE, ParticleTypes.CHERRY_LEAVES, ParticleTypes.SOUL_FIRE_FLAME}[Module.STEPS.setting(0)];
        double side = step % 6 == 0 ? 0.15 : -0.15;
        double yaw = Math.toRadians(client.player.getYaw());
        client.world.addParticleClient(type, client.player.getX() + Math.cos(yaw) * side, client.player.getY() + 0.1,
                client.player.getZ() + Math.sin(yaw) * side, 0, 0.01, 0);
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
        client.player.playSound(sound, 0.8f, 1.2f + (float) Math.random() * 0.4f);
    }
}
