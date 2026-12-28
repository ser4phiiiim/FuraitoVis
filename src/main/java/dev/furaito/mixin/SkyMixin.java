package dev.furaito.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.furaito.Module;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SkyRendering.class)
public class SkyMixin {
    @WrapMethod(method = "updateRenderState", require = 0)
    private void furaito$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state,
                             Operation<Void> original) {
        original.call(world, tickProgress, camera, state);
        if (Module.SKY.enabled) state.skyColor = 0xFF000000 | Module.paint(Module.SKY.setting(0));
    }
}
