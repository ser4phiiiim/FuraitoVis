package dev.neko.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.neko.Anim;
import dev.neko.Module;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Camera.class)
public class CameraMixin {
    @Unique
    private final Anim neko$anim = new Anim();

    @WrapMethod(method = "clipToSpace", require = 0)
    private float neko$smooth(float distance, Operation<Float> original) {
        float full = original.call(distance);
        if (!Module.SMOOTH_F5.enabled) return full;
        return full * neko$anim.progress(new int[]{600, 350, 180}[Module.SMOOTH_F5.setting(0)]);
    }
}
