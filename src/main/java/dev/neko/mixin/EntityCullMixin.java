package dev.neko.mixin;

import dev.neko.Module;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optimizer: small things far away are not drawn. */
@Mixin(EntityRenderManager.class)
public class EntityCullMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private <E extends Entity> void neko$cull(E entity, Frustum frustum, double x, double y, double z,
                                              CallbackInfoReturnable<Boolean> info) {
        if (!Module.OPTIMIZER.enabled || Module.OPTIMIZER.setting(0) == 0) return;
        if (!(entity instanceof ItemEntity || entity instanceof ExperienceOrbEntity || entity instanceof ArmorStandEntity
                || entity instanceof ItemFrameEntity || entity instanceof PaintingEntity)) return;
        double far = Module.OPTIMIZER.setting(0) == 1 ? 48 : 24;
        if (entity.squaredDistanceTo(x, y, z) > far * far) info.setReturnValue(false);
    }
}
