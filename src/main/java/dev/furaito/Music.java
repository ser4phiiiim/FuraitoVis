package dev.furaito;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * What the computer is playing right now. Read locally from the system: Windows media controls,
 * Spotify and Music on macOS, playerctl on Linux. Nothing is sent anywhere.
 */
public final class Music {
    public record Track(String title, String artist, int position, int length, long read) {
        /** Seconds from the start, counted on between two readings. */
        public int now() {
            int value = position + (int) ((System.currentTimeMillis() - read) / 1000);
            return length > 0 ? Math.min(length, value) : value;
        }
    }

    private static volatile Track track;
    private static Thread thread;
    private static Process helper;

    public static Track track() {
        if (thread == null) start();
        Track current = track;
        return current != null && System.currentTimeMillis() - current.read() < 5000 ? current : null;
    }

    private static void start() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        thread = new Thread(() -> {
            try {
                if (os.contains("win")) windows();
                else if (os.contains("mac")) poll("osascript", "-e", mac());
                else poll("playerctl", "metadata", "--format", "{{status}}\t{{title}}\t{{artist}}\t{{position}}\t{{mpris:length}}");
            } catch (IOException | InterruptedException e) {
                System.err.println("[Furaito] music is not available: " + e.getMessage());
            }
        }, "Furaito music");
        thread.setDaemon(true);
        thread.start();
    }

    private static void windows() throws IOException {
        Path script = Backgrounds.folder().getParent().resolve("nowplaying.ps1");
        Files.createDirectories(script.getParent());
        try (InputStream in = Music.class.getResourceAsStream("/assets/furaito/scripts/nowplaying.ps1")) {
            if (in == null) throw new IOException("no script");
            Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
        }
        helper = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-File", script.toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> helper.destroy()));
        try (BufferedReader out = new BufferedReader(new InputStreamReader(helper.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = out.readLine()) != null) {
                String[] v = line.split("\t", -1);
                track = v.length == 4 ? new Track(v[0], v[1], number(v[2], 1), number(v[3], 1), System.currentTimeMillis()) : null;
            }
        }
    }

    /**
     * AppleScript asks "where is the application?" for a program that is not installed,
     * so Spotify is mentioned only when it is there. Music is a part of the system.
     */
    private static String mac() {
        boolean spotify = Files.exists(Path.of("/Applications/Spotify.app"))
                || Files.exists(Path.of(System.getProperty("user.home"), "Applications", "Spotify.app"));
        return (spotify ? block("Spotify", "((duration of current track) * 1000)") : "")
                + block("Music", "(((duration of current track) * 1000000) as integer)") + "return \"\"";
    }

    private static String block(String app, String length) {
        return """
                if application "%s" is running then
                  tell application "%s"
                    if player state is playing then return "Playing" & tab & name of current track & tab & artist of current track & tab & ((player position * 1000000) as integer) & tab & %s
                  end tell
                end if
                """.formatted(app, app, length);
    }

    /** Commands that answer with: status, title, artist, position and length in microseconds. */
    private static void poll(String... command) throws IOException, InterruptedException {
        while (true) {
            Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String line;
            try (BufferedReader out = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                line = out.readLine();
            }
            if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroy();
            String[] v = line == null ? new String[0] : line.split("\t", -1);
            track = v.length == 5 && v[0].equals("Playing")
                    ? new Track(v[1], v[2], number(v[3], 1_000_000), number(v[4], 1_000_000), System.currentTimeMillis()) : null;
            Thread.sleep(1500);
        }
    }

    private static int number(String value, int divider) {
        try {
            return (int) (Double.parseDouble(value.replace(',', '.')) / divider);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
