package dev.furaito;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    public static final int[] COLORS = {0x6FE3C4, 0xFFB08A, 0x8AB4FF, 0xFF7FB0, 0xFFE36E, 0xFF5C66, 0xA77BFF, 0xF4F7FB};
    public static int color = 0;
    /** Values that are not modules, kept in the same file. */
    public static final Properties extra = new Properties();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("furaito.properties");

    public static int accent() {
        return 0xFF000000 | COLORS[color];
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
            color = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), COLORS.length);
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Furaito] config not loaded: " + e.getMessage());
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

    public static void save() {
        Properties p = new Properties();
        p.putAll(extra);
        for (Module m : Module.values()) {
            p.setProperty(m.name(), String.valueOf(m.enabled));
            p.setProperty(m.name() + ".key", String.valueOf(m.key));
            for (int i = 0; i < m.settings.length; i++) p.setProperty(m.name() + "." + i, String.valueOf(m.settings[i].index));
        }
        p.setProperty("color", String.valueOf(color));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Furaito Visuals");
        } catch (IOException e) {
            System.err.println("[Furaito] config not saved: " + e.getMessage());
        }
    }
}
