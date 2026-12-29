package dev.neko;

import net.minecraft.client.MinecraftClient;

/** Numbers of this launch of the game. */
final class Session {
    private static final long START = System.currentTimeMillis();
    static int kills;
    static int deaths;
    private static boolean dead;

    static void tick(MinecraftClient client) {
        if (client.player == null) return;
        boolean now = client.player.isDead();
        if (now && !dead) deaths++;
        dead = now;
    }

    static String time() {
        long minutes = (System.currentTimeMillis() - START) / 60_000;
        return minutes / 60 + " ч " + minutes % 60 + " мин";
    }
}
