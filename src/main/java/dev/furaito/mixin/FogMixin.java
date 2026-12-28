package dev.furaito.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.furaito.Module;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FogRenderer.class)
public class FogMixin {
    @WrapMethod(method = "getFogColor", require = 0)
    private Vector4f furaito$fog(Camera camera, float tickProgress, ClientWorld world, int viewDistance,
                                 float skyDarkness, Operation<Vector4f> original) {
        Vector4f color = original.call(camera, tickProgress, world, viewDistance, skyDarkness);
        // Water, lava and powder snow keep their own colors.
        if (Module.FOG.enabled && camera.getSubmersionType() == CameraSubmersionType.NONE) {
            int rgb = Module.paint(Module.FOG.setting(0));
            color.set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, color.w);
        }
        return color;
    }
}
