package dev.furaito;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/** Remembers where the player died and marks the place with a beam until they come back. */
public final class DeathPoint {
    private static Vec3d place;
    private static Object world;
    private static String dimension = "";
    private static boolean dead;

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            // Another server or world: the old point means nothing there.
            if (client.getNetworkHandler() == null) place = null;
            dead = false;
            return;
        }
        boolean now = client.player.isDead();
        if (now && !dead && Module.DEATH_POINT.enabled) {
            place = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
            dimension = client.world.getRegistryKey().getValue().toString();
            client.player.sendMessage(Text.literal("[Furaito] Смерть на x" + (int) Math.floor(place.x) + " y"
                    + (int) Math.floor(place.y) + " z" + (int) Math.floor(place.z)), false);
        }
        dead = now;
        if (!now && place != null && dimension.equals(client.world.getRegistryKey().getValue().toString())
                && client.player.squaredDistanceTo(place) < 9) place = null;
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.DEATH_POINT.enabled || place == null || client.world == null
                || !dimension.equals(client.world.getRegistryKey().getValue().toString())) return;
        Vec3d camera = context.worldState().cameraRenderState.pos;
        Vec3d at = place.subtract(camera);
        // A far beam is drawn closer so that it does not leave the view distance.
        double far = Math.hypot(at.x, at.z);
        if (far > 96) at = new Vec3d(at.x * 96 / far, at.y, at.z * 96 / far);
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        MatrixStack.Entry entry = context.matrices().peek();
        int color = 0x90000000 | Config.rgb();
        float x = (float) at.x, y = (float) at.y, z = (float) at.z, w = 0.12f;
        quad(buffer, entry, x - w, y, z, x + w, z, y + 80, color);
        quad(buffer, entry, x, y, z - w, x, z + w, y + 80, color);
    }

    private static void quad(VertexConsumer buffer, MatrixStack.Entry entry, float x1, float y1, float z1,
                             float x2, float z2, float y2, int color) {
        buffer.vertex(entry, x1, y1, z1).color(color);
        buffer.vertex(entry, x2, y1, z2).color(color);
        buffer.vertex(entry, x2, y2, z2).color(color);
        buffer.vertex(entry, x1, y2, z1).color(color);
    }
}
