package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.util.Identifier;

/** Blurs the far part of the world with our own post effect, before the hand and the HUD are drawn. */
public final class BlurFog {
    private static final String[] EFFECTS = {"blur_light", "blur_medium", "blur_strong"};

    private static void motion(ObjectAllocator pool) {
        if (!Module.MOTION_BLUR.enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        int kind = Module.MOTION_BLUR.setting(0);
        // The speed kind shows only while really moving fast: sprinting, flying, falling.
        if (kind == 3 && (client.player == null || !client.player.isSprinting() && client.player.getVelocity().lengthSquared() < 0.25)) return;
        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
                Identifier.of("neko", "motion_" + kind), DefaultFramebufferSet.MAIN_ONLY);
        if (effect != null) effect.render(client.getFramebuffer(), pool);
    }

    public static void render(ObjectAllocator pool) {
        motion(pool);
        if (!Module.BLUR_FOG.enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        // A missing or broken shader gives null and is reported in the log by the game itself.
        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
                Identifier.of("neko", EFFECTS[Module.BLUR_FOG.setting(0)]), DefaultFramebufferSet.MAIN_ONLY);
        if (effect != null) effect.render(client.getFramebuffer(), pool);
    }
}
