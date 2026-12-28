package dev.furaito.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.furaito.Module;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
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

    /** Brings the fog closer to the player. */
    @WrapMethod(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", require = 0)
    private void furaito$thickness(ByteBuffer buffer, int position, Vector4f color, float start, float end,
                                   float renderStart, float renderEnd, float skyEnd, float cloudEnd,
                                   Operation<Void> original) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (Module.FOG.enabled && Module.FOG.setting(1) > 0 && client.world != null
                && client.gameRenderer.getCamera().getSubmersionType() == CameraSubmersionType.NONE) {
            float distance = new float[]{96, 48, 24}[Module.FOG.setting(1) - 1];
            start = Math.min(start, distance * 0.1f);
            end = Math.min(end, distance);
            renderStart = Math.min(renderStart, distance * 0.1f);
            renderEnd = Math.min(renderEnd, distance);
        }
        original.call(buffer, position, color, start, end, renderStart, renderEnd, skyEnd, cloudEnd);
    }
}
