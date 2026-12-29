package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Effects {
    private static final Random RANDOM = new Random();
    static final List<Ring> RINGS = new ArrayList<>();
    /** Recent positions of the player, the oldest first. */
    static final List<Ring> TRAIL = new ArrayList<>();
    private static boolean wasOnGround = true;
    private static boolean addedNightVision = false;
    public static long hitTime = 0;
    public static double speed = 0;
    private static LivingEntity lastTarget;
    private static Vec3d lastPos;

    /** A jump circle: where the player jumped from and when. */
    record Ring(Vec3d center, long start) {}

    private static DustParticleEffect dust() {
        return new DustParticleEffect(Config.rgb(), 1.0f);
    }

    /** The entity under the crosshair, or the one hit during the last 3 seconds. */
    public static LivingEntity target(MinecraftClient client) {
        if (client.targetedEntity instanceof LivingEntity living) return living;
        if (lastTarget != null && !lastTarget.isDead() && System.currentTimeMillis() - hitTime < 3000) return lastTarget;
        return null;
    }

    public static void onHit(Entity target) {
        MinecraftClient client = MinecraftClient.getInstance();
        hitTime = System.currentTimeMillis();
        if (target instanceof LivingEntity living) lastTarget = living;
        if (!Module.PARTICLES.enabled || client.world == null) return;
        ParticleEffect effect = switch (Module.PARTICLES.setting(0)) {
            case 1 -> ParticleTypes.CRIT;
            case 2 -> ParticleTypes.HEART;
            case 3 -> ParticleTypes.FLAME;
            case 4 -> ParticleTypes.TOTEM_OF_UNDYING;
            default -> dust();
        };
        int count = new int[]{10, 24, 60}[Module.PARTICLES.setting(1)];
        for (int i = 0; i < count; i++) {
            client.world.addParticleClient(effect, true, true,
                    target.getX() + RANDOM.nextGaussian() * 0.35,
                    target.getBodyY(0.6) + RANDOM.nextGaussian() * 0.35,
                    target.getZ() + RANDOM.nextGaussian() * 0.35,
                    0, 0, 0);
        }
    }

    /** The burst of a totem of undying, without the sound and the animation. */
    private static void totem(MinecraftClient client, Vec3d feet) {
        for (int i = 0; i < 90; i++) {
            client.world.addParticleClient(ParticleTypes.TOTEM_OF_UNDYING, true, true, feet.x, feet.y + 1, feet.z,
                    RANDOM.nextGaussian() * 0.25, RANDOM.nextGaussian() * 0.25 + 0.15, RANDOM.nextGaussian() * 0.25);
        }
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            RINGS.clear();
            Sparks.clear();
            TRAIL.clear();
            addedNightVision = false;
            lastTarget = null;
            lastPos = null;
            return;
        }
        if (client.isPaused()) return;

        Vec3d pos = player.getEntityPos();
        double moved = lastPos == null ? 0 : Math.hypot(pos.x - lastPos.x, pos.z - lastPos.z);
        // Blocks per second; a jump of more than 10 blocks in one tick is a teleport.
        speed = moved > 10 ? 0 : moved * 20;
        lastPos = pos;

        // A teleport must not stretch the trail across the map.
        if (moved > 8) TRAIL.clear();
        long length = new long[]{400, 800, 1600}[Module.TRAIL.setting(1)];
        TRAIL.removeIf(point -> System.currentTimeMillis() - point.start() > length);
        if (!Module.TRAIL.enabled) {
            TRAIL.clear();
        } else if (moved > 0.02) {
            if (Module.TRAIL.setting(0) == 2) Sparks.trail(pos);
            else TRAIL.add(new Ring(pos, System.currentTimeMillis()));
        }

        if (Module.SNOW.enabled) Sparks.snow(client.world, pos, Module.SNOW.setting(0));

        if (Module.ATMOSPHERE.enabled) {
            Sparks.atmosphere(pos, Module.ATMOSPHERE.setting(0), Module.ATMOSPHERE.setting(1));
        }

        if (lastTarget != null) {
            // Some servers remove the victim at once, without a death animation.
            boolean gone = lastTarget.isRemoved() && System.currentTimeMillis() - hitTime < 1000
                    && lastTarget.squaredDistanceTo(player) < 36;
            boolean dead = lastTarget.isDead() || lastTarget.deathTime > 0 || gone;
            if (dead) {
                if (Module.KILL_EFFECT.enabled) {
                    int kind = Plus.limit(Module.KILL_EFFECT.setting(0), 8);
                    if (kind >= 5) KillFx.spawn(lastTarget.getEntityPos(), kind);
                    else if (kind == 4) totem(client, lastTarget.getEntityPos());
                    else Sparks.kill(lastTarget.getEntityPos(), kind);
                }
                lastTarget = null;
            } else if (System.currentTimeMillis() - hitTime > 5000) {
                lastTarget = null;
            }
        }

        if (Module.AUTO_SPRINT.enabled && client.options.forwardKey.isPressed() && !player.isSneaking()
                && !player.isUsingItem() && !player.horizontalCollision
                && player.getHungerManager().getFoodLevel() > 6) {
            player.setSprinting(true);
        }

        if (Module.hidden(1)) {
            client.world.setRainGradient(0);
            client.world.setThunderGradient(0);
        }

        boolean onGround = player.isOnGround();
        boolean jumping = client.options.jumpKey.isPressed() || player.getVelocity().y > 0;
        if (Module.JUMP_CIRCLES.enabled && wasOnGround && !onGround && jumping) {
            RINGS.add(new Ring(player.getEntityPos(), System.currentTimeMillis()));
        }
        wasOnGround = onGround;
        RINGS.removeIf(ring -> System.currentTimeMillis() - ring.start() > 1500);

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
