package dev.neko.mixin;

import dev.neko.Module;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optimizer: chests, signs, heads and other block entities far away are not drawn. */
@Mixin(BlockEntityRenderManager.class)
public class BlockEntityCullMixin {
    @Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private <E extends BlockEntity, S extends BlockEntityRenderState> void neko$cull(E entity, float tickProgress,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumbling, CallbackInfoReturnable<S> info) {
        if (!Module.OPTIMIZER.enabled || Module.OPTIMIZER.setting(2) == 0 || entity instanceof BeaconBlockEntity) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        BlockPos pos = entity.getPos();
        double far = Module.OPTIMIZER.setting(2) == 1 ? 48 : 32;
        if (player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > far * far) info.setReturnValue(null);
    }
}
