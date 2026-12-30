package dev.neko;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    public static final int[] COLORS = {0xF4F7FB, 0x6FE3C4, 0xFFB08A, 0x8AB4FF, 0xFF7FB0, 0xFFE36E, 0xFF5C66, 0xA77BFF};
    public static int color = 0;
    /** Values that are not modules, kept in the same file. */
    public static final Properties extra = new Properties();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("neko.properties");

    /** The number after the ready colors means the player's own one. */
    public static final int OWN = COLORS.length;

    public static int rgb() {
        if (Module.RAINBOW.active()) {
            float speed = new float[]{12000, 6000, 3000}[Module.RAINBOW.setting(0)];
            return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % (long) speed / speed, 0.5f, 1f) & 0xFFFFFF;
        }
        if (color != OWN) return COLORS[color];
        try {
            return Integer.parseInt(extra.getProperty("opt.hex", "FFFFFF"), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }

    public static int accent() {
        return 0xFF000000 | rgb();
    }

    /** Versions before 2.0 had mint first; an untouched mint becomes the new white. */
    private static int saved(Properties p) {
        if (p.getProperty("accent") != null) return Math.floorMod(Integer.parseInt(p.getProperty("accent")), OWN + 1);
        int old = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), OWN);
        return old == 0 || old == 7 ? 0 : old + 1;
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            for (String name : p.stringPropertyNames()) {
                if (name.startsWith("opt.") || name.startsWith("cos.")) extra.setProperty(name, p.getProperty(name));
            }
            for (Module m : Module.values()) {
                String v = p.getProperty(m.name());
                if (v != null) m.enabled = Boolean.parseBoolean(v);
                m.key = Integer.parseInt(p.getProperty(m.name() + ".key", "-1"));
                for (int i = 0; i < m.settings.length; i++) {
                    Setting s = m.settings[i];
                    s.index = Math.floorMod(Integer.parseInt(p.getProperty(m.name() + "." + i, String.valueOf(s.index))), s.values.length);
                }
            }
            migrate(p);
            color = saved(p);
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Neko] config not loaded: " + e.getMessage());
        }
    }

    private static void migrate(Properties p) {
        // Old module, its type option (-1: it had none), its color option, the new category.
        String[][] old = {{"HAT", "0", "1", "HAT"}, {"GLASSES", "1", "0", "GLASSES"}, {"BACKPACK", "0", "1", "BACK"},
                {"CAPE", "-1", "0", "CAPE"}, {"SHOULDER", "0", "1", "SHOULDER"}};
        for (String[] o : old) {
            String key = "cos." + o[3];
            if (extra.containsKey(key) || !Boolean.parseBoolean(p.getProperty(o[0]))) continue;
            int type = o[1].equals("-1") ? 0 : Integer.parseInt(p.getProperty(o[0] + "." + o[1], "0"));
            extra.setProperty(key, String.valueOf(type + 1));
            extra.setProperty(key + ".color", p.getProperty(o[0] + "." + o[2], o[0].equals("GLASSES") ? "1" : "0"));
        }
        String height = p.getProperty("GLASSES.2");
        if (height != null && !extra.containsKey("cos.height")) extra.setProperty("cos.height", height);
        if (!extra.containsKey("cos.HAT") && Boolean.parseBoolean(p.getProperty("CHINA_HAT"))) extra.setProperty("cos.HAT", "11");
    }

    /** Module settings, color and cosmetics as text, for sharing. Names, keys and binds stay at home. */
    public static String export() {
        StringBuilder out = new StringBuilder("color=" + Math.min(color, OWN - 1) + "\n");
        for (Module m : Module.values()) {
            out.append(m.name()).append('=').append(m.enabled).append('\n');
            for (int i = 0; i < m.settings.length; i++) out.append(m.name()).append('.').append(i).append('=').append(m.settings[i].index).append('\n');
        }
        for (String name : extra.stringPropertyNames()) {
            if (name.startsWith("cos.")) out.append(name).append('=').append(extra.getProperty(name)).append('\n');
        }
        return out.toString();
    }

    /** Takes over a shared config; lines that are unknown or broken are skipped. */
    public static void apply(String text) {
        for (String line : text.split("\n")) {
            int at = line.indexOf('=');
            if (at < 1) continue;
            String name = line.substring(0, at);
            String value = line.substring(at + 1).trim();
            if (name.startsWith("cos.")) {
                if (name.matches("cos\\.[A-Za-z.]{1,24}") && value.matches("-?\\d{1,3}")) extra.setProperty(name, value);
                continue;
            }
            try {
                if (name.equals("color")) color = Math.floorMod(Integer.parseInt(value), OWN);
                for (Module m : Module.values()) {
                    if (name.equals(m.name())) m.enabled = Boolean.parseBoolean(value);
                    for (int i = 0; i < m.settings.length; i++) {
                        Setting s = m.settings[i];
                        if (name.equals(m.name() + "." + i)) s.index = Math.floorMod(Integer.parseInt(value), s.values.length);
                    }
                }
            } catch (NumberFormatException ignored) {
                // A broken line does not spoil the rest.
            }
        }
        save();
    }

    public static void save() {
        Properties p = new Properties();
        p.putAll(extra);
        for (Module m : Module.values()) {
            p.setProperty(m.name(), String.valueOf(m.enabled));
            p.setProperty(m.name() + ".key", String.valueOf(m.key));
            for (int i = 0; i < m.settings.length; i++) p.setProperty(m.name() + "." + i, String.valueOf(m.settings[i].index));
        }
        p.setProperty("accent", String.valueOf(color));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Neko Visuals");
        } catch (IOException e) {
            System.err.println("[Neko] config not saved: " + e.getMessage());
        }
    }
}
