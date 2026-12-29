package dev.furaito;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.util.Identifier;

/** Turns the first person hand and the held item into glass, right after they are drawn. */
public final class GlassHands {
    private static final String[] EFFECTS = {"glass_light", "glass_medium", "glass_strong"};

    public static void render(ObjectAllocator pool) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.GLASS_HANDS.enabled || client.player == null || client.options.hudHidden
                || !client.options.getPerspective().isFirstPerson()) return;
        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
                Identifier.of("furaito", EFFECTS[Module.GLASS_HANDS.setting(0)]), DefaultFramebufferSet.MAIN_ONLY);
        if (effect != null) effect.render(client.getFramebuffer(), pool);
    }
}
