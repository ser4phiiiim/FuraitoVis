package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.util.Identifier;

/** Blurs the far part of the world with our own post effect, before the hand and the HUD are drawn. */
public final class BlurFog {
    private static final String[] EFFECTS = {"blur_light", "blur_medium", "blur_strong"};

    public static void render(ObjectAllocator pool) {
        if (!Module.BLUR_FOG.enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        // A missing or broken shader gives null and is reported in the log by the game itself.
        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
                Identifier.of("furaito", EFFECTS[Module.BLUR_FOG.setting(0)]), DefaultFramebufferSet.MAIN_ONLY);
        if (effect != null) effect.render(client.getFramebuffer(), pool);
    }
}
