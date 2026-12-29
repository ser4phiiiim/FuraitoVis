package dev.neko;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Client sounds, custom time and the optimizer. */
public final class Extras {
    public static void toggled(boolean on) {
        play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, on ? 1.5f : 0.7f);
    }

    public static void menu(boolean opened) {
        play(SoundEvents.ITEM_BOOK_PAGE_TURN, opened ? 1.3f : 0.8f);
    }

    private static void play(SoundEvent sound, float pitch) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Module.SOUNDS.enabled || client.player == null) return;
        client.player.playSound(sound, new float[]{0.25f, 0.6f, 1f}[Module.SOUNDS.setting(0)], pitch);
    }

    public static void tick(MinecraftClient client) {
        optimize(client.options);
        background(client);
        if (Module.CUSTOM_TIME.enabled && client.world != null) {
            long time = new long[]{1000, 6000, 12500, 18000}[Module.CUSTOM_TIME.setting(0)];
            client.world.setTime(client.world.getTime(), time, false);
        }
    }

    /** Optimizer: fewer frames while the window of the game is not the active one. */
    private static void background(MinecraftClient client) {
        int choice = Module.OPTIMIZER.enabled ? Module.OPTIMIZER.setting(1) : 0;
        String before = Config.extra.getProperty("opt.fps");
        if (choice > 0 && !client.isWindowFocused()) {
            if (before == null) {
                Config.extra.setProperty("opt.fps", String.valueOf(client.options.getMaxFps().getValue()));
                client.options.getMaxFps().setValue(choice == 1 ? 30 : 10);
            }
        } else if (before != null) {
            client.options.getMaxFps().setValue(Integer.parseInt(before));
            Config.extra.remove("opt.fps");
        }
    }

    /** Lowers the heaviest options and puts the previous values back when turned off. */
    private static void optimize(GameOptions options) {
        String saved = Config.extra.getProperty("opt.saved");
        if (Module.OPTIMIZER.enabled && saved == null) {
            Config.extra.setProperty("opt.saved", options.getCloudRenderMode().getValue().name() + ";"
                    + options.getEntityShadows().getValue() + ";" + options.getBiomeBlendRadius().getValue() + ";"
                    + options.getEntityDistanceScaling().getValue() + ";" + options.getParticles().getValue().name());
            options.getParticles().setValue(ParticlesMode.MINIMAL);
            options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            options.getEntityShadows().setValue(false);
            options.getBiomeBlendRadius().setValue(0);
            options.getEntityDistanceScaling().setValue(0.75);
            Config.save();
        } else if (!Module.OPTIMIZER.enabled && saved != null) {
            String[] v = saved.split(";");
            options.getCloudRenderMode().setValue(CloudRenderMode.valueOf(v[0]));
            options.getEntityShadows().setValue(Boolean.parseBoolean(v[1]));
            options.getBiomeBlendRadius().setValue(Integer.parseInt(v[2]));
            options.getEntityDistanceScaling().setValue(Double.parseDouble(v[3]));
            if (v.length > 4) options.getParticles().setValue(ParticlesMode.valueOf(v[4]));
            Config.extra.remove("opt.saved");
            Config.save();
        }
    }
}
