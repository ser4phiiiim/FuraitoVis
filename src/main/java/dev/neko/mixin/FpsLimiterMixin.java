package dev.neko.mixin;

import dev.neko.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optimizer: fewer frames in the background. Asks the window itself every frame, so nothing can stick. */
@Mixin(InactivityFpsLimiter.class)
public class FpsLimiterMixin {
    @Inject(method = "update", at = @At("RETURN"), cancellable = true, require = 0)
    private void neko$background(CallbackInfoReturnable<Integer> info) {
        if (!Module.OPTIMIZER.enabled || Module.OPTIMIZER.setting(1) == 0) return;
        long window = MinecraftClient.getInstance().getWindow().getHandle();
        if (GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE) return;
        info.setReturnValue(Math.min(info.getReturnValue(), Module.OPTIMIZER.setting(1) == 1 ? 30 : 10));
    }
}
