package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.WeakHashMap;

/** Faces of creatures for the minimap, cut out of the textures the game draws them with. */
final class Heads {
    /** The face on the texture: left, top, width, height, then the size of the whole texture. */
    private record Face(int u, int v, int w, int h, int tw, int th) {}

    private static final Face SQUARE = new Face(8, 8, 8, 8, 64, 64);
    private static final Face FLAT = new Face(8, 8, 8, 8, 64, 32);
    private static final Face NOSE = new Face(8, 8, 8, 10, 64, 64);
    private static final Face PIGLIN = new Face(8, 8, 10, 8, 64, 64);
    private static final Face COW = new Face(6, 6, 8, 8, 64, 64);
    private static final Map<String, Face> FACES = Map.ofEntries(
            Map.entry("zombie", SQUARE), Map.entry("husk", SQUARE), Map.entry("drowned", SQUARE),
            Map.entry("skeleton", FLAT), Map.entry("stray", FLAT), Map.entry("wither_skeleton", FLAT),
            Map.entry("bogged", FLAT), Map.entry("creeper", FLAT), Map.entry("enderman", FLAT),
            Map.entry("blaze", FLAT), Map.entry("slime", FLAT),
            Map.entry("spider", new Face(40, 12, 8, 8, 64, 32)), Map.entry("cave_spider", new Face(40, 12, 8, 8, 64, 32)),
            Map.entry("villager", NOSE), Map.entry("zombie_villager", NOSE), Map.entry("wandering_trader", NOSE),
            Map.entry("pillager", NOSE), Map.entry("vindicator", NOSE), Map.entry("evoker", NOSE),
            Map.entry("witch", new Face(8, 8, 8, 10, 64, 128)),
            Map.entry("iron_golem", new Face(8, 8, 8, 10, 128, 128)),
            Map.entry("piglin", PIGLIN), Map.entry("piglin_brute", PIGLIN), Map.entry("zombified_piglin", PIGLIN),
            Map.entry("pig", SQUARE), Map.entry("cow", COW), Map.entry("mooshroom", COW),
            Map.entry("sheep", new Face(8, 8, 6, 6, 64, 32)),
            Map.entry("chicken", new Face(3, 3, 4, 6, 64, 32)),
            Map.entry("wolf", new Face(4, 4, 6, 6, 64, 32)),
            Map.entry("ghast", new Face(16, 16, 16, 16, 64, 32)));

    /** Asking a renderer for the texture builds a whole render state, so the answer is kept. */
    private static final Map<Entity, Identifier> TEXTURES = new WeakHashMap<>();

    /** Draws the head centred at the point; false when this creature has none to show. */
    static boolean draw(DrawContext context, MinecraftClient client, Entity entity, float x, float y, int size, int rim) {
        if (entity instanceof AbstractClientPlayerEntity player) {
            frame(context, x, y, size, size, rim);
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(x - size / 2f, y - size / 2f);
            PlayerSkinDrawer.draw(context, player.getSkin(), 0, 0, size);
            context.getMatrices().popMatrix();
            return true;
        }
        if (!(entity instanceof LivingEntity living)) return false;
        Face face = FACES.get(Registries.ENTITY_TYPE.getId(entity.getType()).getPath());
        if (face == null) return false;
        Identifier texture = TEXTURES.computeIfAbsent(entity, e -> texture(client, living));
        if (texture == null) return false;
        int most = Math.max(face.w, face.h);
        int w = Math.round(size * face.w / (float) most), h = Math.round(size * face.h / (float) most);
        frame(context, x, y, w, h, rim);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x - w / 2f, y - h / 2f);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, 0, 0, face.u, face.v, w, h, face.w, face.h,
                face.tw, face.th, -1);
        context.getMatrices().popMatrix();
        return true;
    }

    private static void frame(DrawContext context, float x, float y, int w, int h, int rim) {
        Ui.round(context, x - w / 2f - 1, y - h / 2f - 1, w + 2, h + 2, 2, rim);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Identifier texture(MinecraftClient client, LivingEntity entity) {
        try {
            var renderer = client.getEntityRenderDispatcher().getRenderer(entity);
            if (!(renderer instanceof LivingEntityRenderer living)) return null;
            return living.getTexture((net.minecraft.client.render.entity.state.LivingEntityRenderState)
                    ((net.minecraft.client.render.entity.EntityRenderer) living).getAndUpdateRenderState(entity, 1f));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
