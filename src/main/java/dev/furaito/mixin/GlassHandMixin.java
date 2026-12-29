package dev.furaito.mixin;

import dev.furaito.GlassHands;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.memory.ObjectPool;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GlassHandMixin {
    @Shadow
    @Final
    private ObjectPool pool;

    @Inject(method = "renderHand", at = @At("TAIL"), require = 0)
    private void furaito$glass(float tickProgress, boolean sleeping, Matrix4f matrix, CallbackInfo info) {
        if (!sleeping) GlassHands.render(pool);
    }
}
