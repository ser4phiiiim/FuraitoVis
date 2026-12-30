package dev.neko;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Friends, other players' cosmetics and shared configs, kept in Firebase Realtime Database.
 * Nothing is sent until the player turns the cloud on. All network work happens off the game thread.
 */
public final class Cloud {
    // The public web config of the project: access is limited by the database rules, not by this key.
    private static final String KEY = "AIzaSyApDizEVgH4ssUdXNU-8OrJNM1zpNBfR8o";
    private static final String DB = "https://furaitovisuals-default-rtdb.firebaseio.com";
    private static final long ONLINE = 3 * 60_000;

    /** What another player with the client is wearing. */
    public record Look(int[] items, int[] colors, int[] heights, int model, long fetched, long seen) {}
    public record Friend(String uid, String nick, String status, String server, boolean online) {}
    public record Request(String uid, String nick) {}
    public record Shared(String id, String name, String author, String data, boolean mine) {}

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Neko cloud");
        thread.setDaemon(true);
        return thread;
    });
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final Path TOKEN = FabricLoader.getInstance().getConfigDir().resolve("neko.cloud");
    private static final Map<String, Look> LOOKS = new ConcurrentHashMap<>();
    /** When each nick was last asked about, also the ones without the client. */
    private static final Map<String, Long> ASKED = new ConcurrentHashMap<>();

    public static volatile List<Friend> friends = List.of();
    public static volatile List<Request> requests = List.of();
    public static volatile List<Shared> configs = List.of();
    /** The last thing worth telling the player. */
    public static volatile String message = "";
    /** Set by the owner of the database for those who paid for Plus. */
    public static volatile boolean plus;

    private static String uid;
    private static String idToken;
    private static long expires;
    private static int ticks;
    private static String published;

    public static boolean enabled() {
        return Ui.option("cloud", 1, 2) == 1;
    }

    public static boolean sharesServer() {
        return Ui.option("shareServer", 0, 2) == 1;
    }

    public static void setEnabled(boolean on) {
        Ui.setOption("cloud", on ? 1 : 0);
        Config.save();
        if (on) {
            ticks = 0;
        } else {
            LOOKS.clear();
            plus = false;
            Account.items = Set.of();
            Account.linked = false;
            ASKED.clear();
            friends = List.of();
            requests = List.of();
            run(() -> {
                if (published != null) call("DELETE", "players/" + published, null);
                if (uid != null) call("DELETE", "presence/" + uid, null);
                published = null;
            });
        }
    }

    private interface Task {
        void run() throws Exception;
    }

    private static void run(Task task) {
        WORKER.execute(() -> {
            try {
                task.run();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                message = "Облако: " + e.getMessage();
                System.err.println("[Neko] cloud: " + e);
            }
        });
    }

    // ---- network (worker thread only) ----

    private static JsonObject post(String url, String type, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", type).POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("вход не удался (" + response.statusCode() + ")");
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    /** Anonymous sign-in; the refresh token keeps the same account between launches. */
    private static void auth() throws Exception {
        if (idToken != null && System.currentTimeMillis() < expires) return;
        if (Files.exists(TOKEN)) {
            JsonObject r = post("https://securetoken.googleapis.com/v1/token?key=" + KEY,
                    "application/x-www-form-urlencoded",
                    "grant_type=refresh_token&refresh_token=" + Files.readString(TOKEN).trim());
            idToken = r.get("id_token").getAsString();
            uid = r.get("user_id").getAsString();
            Files.writeString(TOKEN, r.get("refresh_token").getAsString());
        } else {
            JsonObject r = post("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=" + KEY,
                    "application/json", "{\"returnSecureToken\":true}");
            idToken = r.get("idToken").getAsString();
            uid = r.get("localId").getAsString();
            Files.writeString(TOKEN, r.get("refreshToken").getAsString());
        }
        expires = System.currentTimeMillis() + 50 * 60_000;
    }

    static JsonElement call(String method, String path, JsonObject body) throws Exception {
        return call(method, path, "", body);
    }

    private static JsonElement call(String method, String path, String query, JsonObject body) throws Exception {
        auth();
        HttpRequest request = HttpRequest.newBuilder(URI.create(DB + "/" + path + ".json?auth=" + idToken + query))
                .timeout(Duration.ofSeconds(10))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 401) throw new IOException("нет доступа, проверь правила базы");
        if (response.statusCode() != 200) throw new IOException("ошибка " + response.statusCode());
        return JsonParser.parseString(response.body());
    }

    // ---- reading answers safely: other players write these values ----

    private static JsonObject object(JsonElement e) {
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    private static String string(JsonObject o, String key, int max) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive()) return "";
        String value = e.getAsString().replaceAll("[\\p{Cntrl}§]", "");
        return value.length() > max ? value.substring(0, max) : value;
    }

    private static long number(JsonObject o, String key) {
        try {
            JsonElement e = o.get(key);
            return e == null ? 0 : e.getAsLong();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static String key(String nick) {
        return nick.toLowerCase(Locale.ROOT);
    }

    private static boolean validNick(String nick) {
        return nick.matches("[A-Za-z0-9_]{1,16}");
    }

    private static JsonObject timestamp() {
        JsonObject o = new JsonObject();
        o.addProperty(".sv", "timestamp");
        return o;
    }

    // ---- presence and cosmetics ----

    /** Called every client tick. */
    public static void tick(MinecraftClient client) {
        if (!enabled()) return;
        int now = ticks++;
        if (now % (20 * 45) == 0) publish(client);
        if (now % 100 == 20 && client.world != null && client.getNetworkHandler() != null) {
            // Players around go first, then the rest of the tab list, a few at a time.
            Set<String> nicks = new LinkedHashSet<>();
            for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
                if (player != client.player) nicks.add(player.getName().getString());
            }
            for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
                nicks.add(entry.getProfile().name());
            }
            nicks.remove(client.getSession().getUsername());
            int asked = 0;
            for (String nick : nicks) {
                if (asked >= 10) break;
                if (!validNick(nick)) continue;
                Long last = ASKED.get(key(nick));
                if (last != null && System.currentTimeMillis() - last < 60_000) continue;
                ASKED.put(key(nick), System.currentTimeMillis());
                asked++;
                run(() -> fetchLook(key(nick)));
            }
        }
    }

    /** True for this player and for everyone seen online with the client. */
    public static boolean uses(String nick) {
        return enabled() && (nick.equals(MinecraftClient.getInstance().getSession().getUsername()) || look(nick) != null);
    }

    private static void publish(MinecraftClient client) {
        String nick = client.getSession().getUsername();
        if (!validNick(nick)) return;
        JsonObject me = new JsonObject();
        me.addProperty("nick", nick);
        me.addProperty("status", Config.extra.getProperty("opt.status", ""));
        me.addProperty("cos", cosmetics());
        me.add("seen", timestamp());
        String server = sharesServer() && client.getCurrentServerEntry() != null && client.world != null
                ? client.getCurrentServerEntry().address : "";
        run(() -> {
            auth();
            me.addProperty("uid", uid);
            call("PUT", "players/" + key(nick), me);
            published = key(nick);
            JsonObject presence = new JsonObject();
            presence.addProperty("server", server);
            call("PUT", "presence/" + uid, presence);
            // Separate: older database rules do not have these two places yet.
            try {
                call("PUT", "online/" + uid, timestamp());
                JsonElement paid = call("GET", "plus/" + key(nick), null);
                plus = Account.refresh(uid, paid != null && paid.isJsonPrimitive() && paid.getAsBoolean());
            } catch (IOException old) {
                System.err.println("[Neko] online/plus: " + old.getMessage());
            }
        });
    }

    /** "item:color" for every category, then the height of the glasses. */
    private static String cosmetics() {
        StringBuilder out = new StringBuilder();
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            if (c == Cosmetics.Category.ARMOR) continue;
            int color = c.colorOption();
            // "Color of the client" means the color of its owner, so the real color is sent.
            out.append(c.selected()).append(':').append(Cosmetics.color(color) & 0xFFFFFF).append(',');
        }
        if (Module.ANIME_MODEL.enabled) out.append('m').append(Module.ANIME_MODEL.setting(0)).append(',');
        out.append('h');
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            if (c != Cosmetics.Category.ARMOR) out.append(Cosmetics.height(c)).append(';');
        }
        // Older versions read the last number as the height of the glasses.
        return out.append(',').append(Cosmetics.height(Cosmetics.Category.GLASSES)).toString();
    }

    private static void fetchLook(String nick) throws Exception {
        JsonObject o = object(call("GET", "players/" + nick, null));
        Cosmetics.Category[] all = Cosmetics.Category.values();
        int[] items = new int[all.length];
        int[] colors = new int[all.length];
        String[] parts = string(o, "cos", 200).split(",");
        int[] heights = new int[all.length];
        try {
            for (int i = 0; i < all.length - 1 && i + 1 < parts.length; i++) {
                String[] pair = parts[i].split(":");
                int item = Integer.parseInt(pair[0]);
                items[i] = item > 0 && item <= all[i].items.length ? item : 0;
                colors[i] = 0xFF000000 | Integer.parseInt(pair[1]);
            }
            for (String part : parts) {
                if (!part.startsWith("h")) continue;
                String[] values = part.substring(1).split(";");
                for (int i = 0; i < all.length && i < values.length; i++) {
                    heights[i] = Cosmetics.limit(all[i], Integer.parseInt(values[i]));
                }
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            items = new int[all.length];
        }
        int model = -1;
        for (String part : parts) {
            if (part.matches("m[0-9]{1,2}")) model = Integer.parseInt(part.substring(1));
        }
        LOOKS.put(nick, new Look(items, colors, heights, model, System.currentTimeMillis(), number(o, "seen")));
    }

    /** Cosmetics of another player, or null when there are none to show. */
    public static Look look(String nick) {
        Look look = LOOKS.get(key(nick));
        return look != null && Math.abs(look.fetched - look.seen) < ONLINE + 120_000 ? look : null;
    }

    // ---- friends ----

    public static void refreshFriends() {
        if (!enabled()) return;
        run(() -> {
            auth();
            List<Friend> list = new ArrayList<>();
            for (Map.Entry<String, JsonElement> e : object(call("GET", "friends/" + uid, null)).entrySet()) {
                String nick = string(object(e.getValue()), "nick", 16);
                if (!validNick(nick)) continue;
                JsonObject player = object(call("GET", "players/" + key(nick), null));
                boolean same = e.getKey().equals(string(player, "uid", 128));
                boolean online = same && System.currentTimeMillis() - number(player, "seen") < ONLINE;
                String server = "";
                if (online) {
                    try {
                        server = string(object(call("GET", "presence/" + e.getKey(), null)), "server", 100);
                    } catch (IOException hidden) {
                        // The other side has removed us already.
                    }
                }
                list.add(new Friend(e.getKey(), nick, same ? string(player, "status", 32) : "", server, online));
            }
            list.sort((a, b) -> Boolean.compare(b.online, a.online));
            friends = list;
            List<Request> incoming = new ArrayList<>();
            for (Map.Entry<String, JsonElement> e : object(call("GET", "requests/" + uid, null)).entrySet()) {
                String nick = string(object(e.getValue()), "nick", 16);
                if (validNick(nick)) incoming.add(new Request(e.getKey(), nick));
            }
            requests = incoming;
        });
    }

    private static JsonObject named(String nick) {
        JsonObject o = new JsonObject();
        o.addProperty("nick", nick);
        return o;
    }

    public static void addFriend(String nick) {
        String mine = MinecraftClient.getInstance().getSession().getUsername();
        if (!validNick(nick) || nick.equalsIgnoreCase(mine)) {
            message = "Неверный ник";
            return;
        }
        message = "Ищу " + nick + "...";
        run(() -> {
            auth();
            String other = string(object(call("GET", "players/" + key(nick), null)), "uid", 128);
            if (!other.matches("[A-Za-z0-9]+")) {
                message = nick + " ещё не включал облако";
                return;
            }
            call("PUT", "requests/" + other + "/" + uid, named(mine));
            // Our own side of the friendship: lets them see which server we are on.
            call("PUT", "friends/" + uid + "/" + other, named(nick));
            message = "Заявка отправлена";
            refreshFriends();
        });
    }

    public static void accept(Request request) {
        String mine = MinecraftClient.getInstance().getSession().getUsername();
        run(() -> {
            auth();
            call("PUT", "friends/" + uid + "/" + request.uid, named(request.nick));
            call("PUT", "friends/" + request.uid + "/" + uid, named(mine));
            call("DELETE", "requests/" + uid + "/" + request.uid, null);
            refreshFriends();
        });
    }

    public static void decline(Request request) {
        run(() -> {
            auth();
            call("DELETE", "friends/" + request.uid + "/" + uid, null);
            call("DELETE", "requests/" + uid + "/" + request.uid, null);
            refreshFriends();
        });
    }

    public static void remove(Friend friend) {
        run(() -> {
            auth();
            call("DELETE", "friends/" + uid + "/" + friend.uid, null);
            call("DELETE", "friends/" + friend.uid + "/" + uid, null);
            call("DELETE", "requests/" + friend.uid + "/" + uid, null);
            refreshFriends();
        });
    }

    // ---- configs ----

    public static void refreshConfigs() {
        if (!enabled()) return;
        run(() -> {
            auth();
            JsonObject all = object(call("GET", "configs", "&orderBy=%22time%22&limitToLast=30", null));
            List<Shared> list = new ArrayList<>();
            all.entrySet().stream()
                    .sorted((a, b) -> Long.compare(number(object(b.getValue()), "time"), number(object(a.getValue()), "time")))
                    .forEach(e -> {
                        JsonObject o = object(e.getValue());
                        if (e.getKey().matches("[A-Za-z0-9_-]+")) {
                            list.add(new Shared(e.getKey(), string(o, "name", 24), string(o, "author", 16),
                                    o.has("data") ? o.get("data").getAsString() : "", uid.equals(string(o, "owner", 128))));
                        }
                    });
            configs = list;
        });
    }

    public static void publishConfig(String name) {
        JsonObject o = new JsonObject();
        o.addProperty("name", name);
        o.addProperty("author", MinecraftClient.getInstance().getSession().getUsername());
        o.addProperty("data", Config.export());
        o.add("time", timestamp());
        run(() -> {
            auth();
            o.addProperty("owner", uid);
            call("POST", "configs", o);
            message = "Конфиг выложен";
            refreshConfigs();
        });
    }

    public static void deleteConfig(Shared config) {
        run(() -> {
            call("DELETE", "configs/" + config.id, null);
            refreshConfigs();
        });
    }
}
