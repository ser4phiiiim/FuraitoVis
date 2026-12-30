package dev.neko;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModOrigin;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

/** Downloads a newer release of this mod and swaps the jar after the game closes. */
public final class Updater {
    private static final String LATEST = "https://api.github.com/repos/ser4phiiiim/FuraitoVis/releases/latest";
    private static final String FILES = "https://github.com/ser4phiiiim/FuraitoVis/releases/download/";
    /** What to tell the player; shown once, when there is a world to show it in. */
    public static volatile String message = "";
    private static final int[] MINUTES = {3, 5, 10};
    private static volatile boolean checking, done;
    private static long last;

    public static void tick() {
        if (done || checking || !Module.AUTO_UPDATE.enabled) return;
        long now = System.currentTimeMillis();
        if (last != 0 && now - last < MINUTES[Module.AUTO_UPDATE.setting(0)] * 60_000L) return;
        last = now;
        checking = true;
        Thread thread = new Thread(() -> {
            try {
                check();
            } catch (Exception e) {
                System.err.println("[Neko] update: " + e);
            } finally {
                checking = false;
            }
        }, "Neko update");
        thread.setDaemon(true);
        thread.start();
    }

    private static void check() throws Exception {
        var mod = FabricLoader.getInstance().getModContainer("neko").orElse(null);
        if (mod == null || mod.getOrigin().getKind() != ModOrigin.Kind.PATH) return;
        Path old = mod.getOrigin().getPaths().get(0).toAbsolutePath();
        if (!old.toString().endsWith(".jar") || !Files.isRegularFile(old)) return;

        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        HttpResponse<String> answer = http.send(HttpRequest.newBuilder(URI.create(LATEST))
                .timeout(Duration.ofSeconds(15)).build(), HttpResponse.BodyHandlers.ofString());
        if (answer.statusCode() != 200) return;
        JsonObject release = JsonParser.parseString(answer.body()).getAsJsonObject();
        String version = release.get("tag_name").getAsString().replaceFirst("^v", "");
        if (!version.matches("[0-9]+(\\.[0-9]+){1,3}")
                || Version.parse(version).compareTo(mod.getMetadata().getVersion()) <= 0) return;

        for (JsonElement element : release.getAsJsonArray("assets")) {
            JsonObject asset = element.getAsJsonObject();
            String name = asset.get("name").getAsString();
            String url = asset.get("browser_download_url").getAsString();
            if (!name.equals("neko-visuals-" + version + ".jar") || !url.startsWith(FILES)) continue;
            Path fresh = old.resolveSibling(name + ".download");
            HttpResponse<InputStream> file = http.send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMinutes(3)).build(), HttpResponse.BodyHandlers.ofInputStream());
            if (file.statusCode() != 200) return;
            try (InputStream in = file.body()) {
                Files.copy(in, fresh, StandardCopyOption.REPLACE_EXISTING);
            }
            // The size and the hash GitHub lists must match, or the file is thrown away.
            boolean whole = Files.size(fresh) == asset.get("size").getAsLong();
            JsonElement digest = asset.get("digest");
            if (whole && digest != null && !digest.isJsonNull()) {
                byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(fresh));
                whole = digest.getAsString().equals("sha256:" + HexFormat.of().formatHex(hash));
            }
            if (!whole) {
                Files.delete(fresh);
                return;
            }
            install(old, fresh, old.resolveSibling(name));
            // One download a launch: the jar is swapped when the game closes.
            done = true;
            message = "Neko " + version + " скачан: перезапусти игру";
            return;
        }
    }

    private static void install(Path old, Path fresh, Path target) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                // The helper runs from a copy of the new jar outside the mods folder.
                Path helper = Files.createTempFile("neko-swap", ".jar");
                Files.copy(fresh, helper, StandardCopyOption.REPLACE_EXISTING);
                boolean windows = System.getProperty("os.name").startsWith("Windows");
                Path java = Path.of(System.getProperty("java.home"), "bin", windows ? "javaw.exe" : "java");
                new ProcessBuilder(java.toString(), "-cp", helper.toString(), Swap.class.getName(),
                        String.valueOf(ProcessHandle.current().pid()), old.toString(), fresh.toString(), target.toString())
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            } catch (Exception e) {
                System.err.println("[Neko] update not installed: " + e);
            }
        }, "Neko update install"));
    }
}
