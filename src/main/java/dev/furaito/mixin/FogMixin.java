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
import org.spongepowered.asm.mixin.Unique;

import java.nio.ByteBuffer;

@Mixin(FogRenderer.class)
public class FogMixin {
    /** Water, lava and powder snow keep their own fog. */
    @Unique
    private boolean furaito$inAir;

    @WrapMethod(method = "getFogColor", require = 0)
    private Vector4f furaito$color(Camera camera, float tickProgress, ClientWorld world, int viewDistance,
                                   float skyDarkness, Operation<Vector4f> original) {
        Vector4f color = original.call(camera, tickProgress, world, viewDistance, skyDarkness);
        furaito$inAir = camera.getSubmersionType() == CameraSubmersionType.NONE;
        if (Module.FOG.enabled && furaito$inAir) {
            int rgb = Module.paint(Module.FOG.setting(0));
            color.set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, color.w);
        }
        return color;
    }

    @WrapMethod(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", require = 0)
    private void furaito$distance(ByteBuffer buffer, int position, Vector4f color, float start, float end,
                                  float renderStart, float renderEnd, float skyEnd, float cloudEnd,
                                  Operation<Void> original) {
        if (Module.FOG.enabled && furaito$inAir && Module.FOG.setting(1) > 0) {
            // Fog that starts at the camera and thickens slowly gives a soft, hazy picture.
            start = -8;
            end = new float[]{0, 160, 80, 40}[Module.FOG.setting(1)];
        }
        original.call(buffer, position, color, start, end, renderStart, renderEnd, skyEnd, cloudEnd);
    }
}
