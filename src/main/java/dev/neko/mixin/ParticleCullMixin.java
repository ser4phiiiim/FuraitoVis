package dev.neko.mixin;

import dev.neko.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optimizer: particles far away are not created at all. */
@Mixin(ParticleManager.class)
public class ParticleCullMixin {
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void neko$cull(ParticleEffect effect, double x, double y, double z, double vx, double vy, double vz,
                           CallbackInfoReturnable<Particle> info) {
        if (!Module.OPTIMIZER.enabled || Module.OPTIMIZER.setting(3) == 0) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        double far = Module.OPTIMIZER.setting(3) == 1 ? 24 : 12;
        if (player.squaredDistanceTo(x, y, z) > far * far) info.setReturnValue(null);
    }
}
