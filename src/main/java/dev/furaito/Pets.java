package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.FoxEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A pet that exists only on this client. It can't be hit or pushed, so no packets about it
 * are ever sent to the server.
 */
public final class Pets {
    /** Marks our pets so that other visuals skip them. */
    public interface Pet {}

    private static final int ID = -7331;
    private static LivingEntity pet;
    private static int kind = -1;

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            pet = null;
            return;
        }
        boolean wrong = pet != null && (kind != Module.PETS.setting(0) || pet.getEntityWorld() != client.world);
        if (pet != null && (!Module.PETS.enabled || wrong || pet.isRemoved())) {
            if (pet.getEntityWorld() == client.world) client.world.removeEntity(ID, Entity.RemovalReason.DISCARDED);
            pet = null;
        }
        if (Module.PETS.enabled && pet == null) {
            kind = Module.PETS.setting(0);
            pet = switch (kind) {
                case 1 -> new Cat(client.world);
                case 2 -> new Dog(client.world);
                default -> new Fox(client.world);
            };
            pet.setId(ID);
            pet.noClip = true;
            pet.setNoGravity(true);
            pet.setSilent(true);
            pet.setPosition(client.player.getX() + 1, client.player.getY(), client.player.getZ() + 1);
            client.world.addEntity(pet);
        }
    }

    private static void follow(LivingEntity animal) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        Vec3d owner = client.player.getEntityPos();
        Vec3d from = animal.getEntityPos();
        double dx = owner.x - from.x;
        double dz = owner.z - from.z;
        double distance = Math.hypot(dx, dz);
        if (distance > 16) {
            animal.setPosition(owner.x + 1, owner.y, owner.z + 1);
            return;
        }
        double step = distance > 2 ? Math.min((distance - 2) * 0.25, 0.6) : 0;
        double nx = distance > 0 ? dx / distance : 0;
        double nz = distance > 0 ? dz / distance : 0;
        animal.setPosition(from.x + nx * step, from.y + (owner.y - from.y) * 0.25, from.z + nz * step);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        animal.setYaw(yaw);
        animal.setHeadYaw(yaw);
        animal.setBodyYaw(yaw);
    }

    private static final class Fox extends FoxEntity implements Pet {
        Fox(World world) { super(EntityType.FOX, world); }
        @Override public void tick() { follow(this); super.tick(); }
        @Override public boolean canHit() { return false; }
        @Override public boolean isPushable() { return false; }
    }

    private static final class Cat extends CatEntity implements Pet {
        Cat(World world) { super(EntityType.CAT, world); }
        @Override public void tick() { follow(this); super.tick(); }
        @Override public boolean canHit() { return false; }
        @Override public boolean isPushable() { return false; }
    }

    private static final class Dog extends WolfEntity implements Pet {
        Dog(World world) { super(EntityType.WOLF, world); }
        @Override public void tick() { follow(this); super.tick(); }
        @Override public boolean canHit() { return false; }
        @Override public boolean isPushable() { return false; }
    }
}
