package dev.furaito;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    public static final int[] COLORS = {0x6FE3C4, 0xFFB08A, 0x8AB4FF, 0xFF7FB0, 0xFFE36E};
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
            color = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), COLORS.length);
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Furaito] config not loaded: " + e.getMessage());
        }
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
