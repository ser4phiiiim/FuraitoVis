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
    private static final List<Ring> RINGS = new ArrayList<>();
    private static boolean wasOnGround = true;
    private static boolean addedNightVision = false;
    public static long hitTime = 0;
    public static double speed = 0;
    private static LivingEntity lastTarget;
    private static Vec3d lastPos;
    private static int ticks = 0;

    private static final class Ring {
        final Vec3d center;
        int age = 0;

        Ring(Vec3d center) { this.center = center; }
    }

    private static DustParticleEffect dust() {
        return new DustParticleEffect(Config.COLORS[Config.color], 1.0f);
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
            default -> dust();
        };
        int count = new int[]{10, 24, 60}[Module.PARTICLES.setting(1)];
        for (int i = 0; i < count; i++) {
            client.world.addParticleClient(effect,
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
            lastTarget = null;
            lastPos = null;
            return;
        }
        if (client.isPaused()) return;

        ticks++;
        Vec3d pos = player.getEntityPos();
        double moved = lastPos == null ? 0 : Math.hypot(pos.x - lastPos.x, pos.z - lastPos.z);
        // Blocks per second; a jump of more than 10 blocks in one tick is a teleport.
        speed = moved > 10 ? 0 : moved * 20;
        lastPos = pos;

        if (Module.TRAIL.enabled && moved > 0.05) {
            client.world.addParticleClient(dust(), pos.x, pos.y + 0.15, pos.z, 0, 0, 0);
        }

        if (Module.CHINA_HAT.enabled && ticks % 3 == 0 && !client.options.getPerspective().isFirstPerson()) {
            double top = pos.y + player.getHeight() + 0.35;
            DustParticleEffect small = new DustParticleEffect(Config.COLORS[Config.color], 0.5f);
            for (int ring = 1; ring <= 3; ring++) {
                for (int i = 0; i < ring * 7; i++) {
                    double a = Math.PI * 2 * i / (ring * 7);
                    client.world.addParticleClient(small,
                            pos.x + Math.cos(a) * ring * 0.18, top - ring * 0.09, pos.z + Math.sin(a) * ring * 0.18,
                            0, 0, 0);
                }
            }
        }

        if (Module.SNOW.enabled) {
            for (int i = 0; i < 3; i++) {
                client.world.addParticleClient(ParticleTypes.SNOWFLAKE,
                        pos.x + (RANDOM.nextDouble() - 0.5) * 16,
                        pos.y + 2 + RANDOM.nextDouble() * 5,
                        pos.z + (RANDOM.nextDouble() - 0.5) * 16,
                        0, -0.05, 0);
            }
        }

        if (Module.ATMOSPHERE.enabled) {
            ParticleEffect air = switch (Module.ATMOSPHERE.setting(0)) {
                case 1 -> ParticleTypes.CHERRY_LEAVES;
                case 2 -> ParticleTypes.WHITE_ASH;
                case 3 -> ParticleTypes.SCULK_SOUL;
                case 4 -> ParticleTypes.PORTAL;
                case 5 -> ParticleTypes.HEART;
                case 6 -> dust();
                default -> ParticleTypes.END_ROD;
            };
            int amount = new int[]{1, 3, 8}[Module.ATMOSPHERE.setting(1)];
            for (int i = 0; i < amount; i++) {
                client.world.addParticleClient(air,
                        pos.x + (RANDOM.nextDouble() - 0.5) * 20,
                        pos.y + RANDOM.nextDouble() * 7,
                        pos.z + (RANDOM.nextDouble() - 0.5) * 20,
                        (RANDOM.nextDouble() - 0.5) * 0.02, (RANDOM.nextDouble() - 0.5) * 0.02,
                        (RANDOM.nextDouble() - 0.5) * 0.02);
            }
        }

        if (lastTarget != null) {
            if (System.currentTimeMillis() - hitTime > 3000) {
                lastTarget = null;
            } else if (lastTarget.isDead()) {
                if (Module.KILL_EFFECT.enabled) {
                    for (int i = 0; i < 60; i++) {
                        client.world.addParticleClient(dust(),
                                lastTarget.getX() + RANDOM.nextGaussian() * 0.3,
                                lastTarget.getY() + RANDOM.nextDouble() * 3,
                                lastTarget.getZ() + RANDOM.nextGaussian() * 0.3,
                                0, 0, 0);
                    }
                }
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
        if (Module.JUMP_CIRCLES.enabled && wasOnGround && !onGround && player.getVelocity().y > 0) {
            RINGS.add(new Ring(player.getEntityPos()));
        }
        wasOnGround = onGround;

        for (Ring ring : RINGS) {
            double radius = 0.6 + ring.age * new double[]{0.05, 0.1, 0.18}[Module.JUMP_CIRCLES.setting(0)];
            // A new circle every 4 ticks, so the rings stay separate instead of filling a disc.
            for (int i = 0; ring.age % 4 == 0 && ring.age / 4 < 1 + Module.JUMP_CIRCLES.setting(1) * 2 && i < 40; i++) {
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
