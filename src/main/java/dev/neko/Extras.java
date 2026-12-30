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
        client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(sound, pitch,
                new float[]{0.25f, 0.6f, 1f}[Module.SOUNDS.setting(0)]));
    }

    public static void tick(MinecraftClient client) {
        optimize(client.options);
        background(client);
        graphics(client.options);
        distance(client.options);
        if (Module.CUSTOM_TIME.enabled && client.world != null) {
            long time = new long[]{1000, 6000, 12500, 18000}[Module.CUSTOM_TIME.setting(0)];
            client.world.setTime(client.world.getTime(), time, false);
        }
    }

    /**
     * Older versions wrote the background limit into the FPS option itself and it could stay there.
     * Put the saved value back once; the limit now lives in FpsLimiterMixin.
     */
    private static void background(MinecraftClient client) {
        String before = Config.extra.getProperty("opt.fps");
        if (before == null) return;
        client.options.getMaxFps().setValue(Integer.parseInt(before));
        Config.extra.remove("opt.fps");
        Config.save();
    }

    /** "Light graphics": smooth lighting, leaves, vignette and blur off while the setting is on. */
    private static void graphics(GameOptions options) {
        boolean wanted = Module.OPTIMIZER.enabled && Module.OPTIMIZER.setting(4) == 1;
        String saved = Config.extra.getProperty("opt.gfx");
        if (wanted && saved == null) {
            Config.extra.setProperty("opt.gfx", options.getAo().getValue() + ";" + options.getVignette().getValue() + ";"
                    + options.getImprovedTransparency().getValue() + ";" + options.getCutoutLeaves().getValue() + ";"
                    + options.getMenuBackgroundBlurriness().getValue());
            options.getAo().setValue(false);
            options.getVignette().setValue(false);
            options.getImprovedTransparency().setValue(false);
            options.getCutoutLeaves().setValue(false);
            options.getMenuBackgroundBlurriness().setValue(0);
            Config.save();
        } else if (!wanted && saved != null) {
            String[] v = saved.split(";");
            options.getAo().setValue(Boolean.parseBoolean(v[0]));
            options.getVignette().setValue(Boolean.parseBoolean(v[1]));
            options.getImprovedTransparency().setValue(Boolean.parseBoolean(v[2]));
            options.getCutoutLeaves().setValue(Boolean.parseBoolean(v[3]));
            options.getMenuBackgroundBlurriness().setValue(Integer.parseInt(v[4]));
            Config.extra.remove("opt.gfx");
            Config.save();
        }
    }

    /** Caps the render distance, and gives the player's own value back afterwards. */
    private static void distance(GameOptions options) {
        int choice = Module.OPTIMIZER.enabled ? Module.OPTIMIZER.setting(5) : 0;
        String saved = Config.extra.getProperty("opt.view");
        if (choice > 0) {
            int own = saved == null ? options.getViewDistance().getValue() : Integer.parseInt(saved);
            int wanted = Math.min(own, choice == 1 ? 8 : 6);
            if (saved == null) {
                Config.extra.setProperty("opt.view", String.valueOf(own));
                Config.save();
            }
            if (options.getViewDistance().getValue() != wanted) options.getViewDistance().setValue(wanted);
        } else if (saved != null) {
            options.getViewDistance().setValue(Integer.parseInt(saved));
            Config.extra.remove("opt.view");
            Config.save();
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
