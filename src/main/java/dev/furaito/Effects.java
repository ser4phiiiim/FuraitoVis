package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Effects {
    private static final Random RANDOM = new Random();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static boolean wasOnGround = true;
    private static boolean addedNightVision = false;
    public static long hitTime = 0;

    private static final class Ring {
        final Vec3d center;
        int age = 0;

        Ring(Vec3d center) { this.center = center; }
    }

    private static DustParticleEffect dust() {
        return new DustParticleEffect(Config.COLORS[Config.color], 1.0f);
    }

    public static void onHit(Entity target) {
        MinecraftClient client = MinecraftClient.getInstance();
        hitTime = System.currentTimeMillis();
        if (!Module.PARTICLES.enabled || client.world == null) return;
        for (int i = 0; i < 24; i++) {
            client.world.addParticleClient(dust(),
                    target.getX() + RANDOM.nextGaussian() * 0.35,
                    target.getBodyY(0.6) + RANDOM.nextGaussian() * 0.35,
                    target.getZ() + RANDOM.nextGaussian() * 0.35,
                    0, 0, 0);
        }
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            RINGS.clear();
            addedNightVision = false;
            return;
        }
        if (client.isPaused()) return;

        boolean onGround = player.isOnGround();
        if (Module.JUMP_CIRCLES.enabled && wasOnGround && !onGround && player.getVelocity().y > 0) {
            RINGS.add(new Ring(player.getEntityPos()));
        }
        wasOnGround = onGround;

        for (Ring ring : RINGS) {
            double radius = 0.6 + ring.age * 0.1;
            // A new circle every 4 ticks, so the rings stay separate instead of filling a disc.
            for (int i = 0; ring.age % 4 == 0 && i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                client.world.addParticleClient(dust(),
                        ring.center.x + Math.cos(a) * radius,
                        ring.center.y + 0.05,
                        ring.center.z + Math.sin(a) * radius,
                        0, 0, 0);
            }
            ring.age++;
        }
        RINGS.removeIf(ring -> ring.age > 16);

        // Night vision is added only on this client; a real one from the server is left alone.
        if (Module.FULL_BRIGHT.enabled) {
            StatusEffectInstance current = player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (current == null || (addedNightVision && current.getDuration() < 300)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
                addedNightVision = true;
            }
        } else if (addedNightVision) {
            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            addedNightVision = false;
        }
    }
}
