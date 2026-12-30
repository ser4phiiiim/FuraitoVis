package dev.neko;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Set;

/** The link between this client and an account of the site: what that account owns. */
public final class Account {
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    /** Paid cosmetics the linked account owns, by their ids. */
    public static volatile Set<String> items = Set.of();
    public static volatile boolean linked;

    /** The code typed on the site to link this client. Made once and kept. */
    public static String code() {
        String code = Config.extra.getProperty("opt.code", "");
        if (code.matches("[A-Z2-9]{10}")) return code;
        SecureRandom random = new SecureRandom();
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 10; i++) out.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        Config.extra.setProperty("opt.code", out.toString());
        Config.save();
        return out.toString();
    }

    /** A hash of a few facts about the computer; the facts themselves are never sent. */
    private static String hwid() {
        try {
            String facts = System.getProperty("os.name") + '|' + System.getProperty("os.arch") + '|'
                    + System.getProperty("user.name") + '|' + System.getenv("COMPUTERNAME") + '|'
                    + Runtime.getRuntime().availableProcessors();
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(facts.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8).toUpperCase();
        } catch (java.security.NoSuchAlgorithmException e) {
            return "";
        }
    }

    /** The prize of an advent door follows from the server time it was opened at; the site does the same. */
    private static String prize(long time) {
        long r = time % 1000;
        return r < 50 ? "plus" : r < 100 ? "dragon" : r < 150 ? "phoenix" : r < 200 ? "drake" : "";
    }

    /** Runs on the cloud thread. Returns whether Neko Plus is active. */
    static boolean refresh(String uid, boolean byNick) throws Exception {
        String code = code();
        var session = MinecraftClient.getInstance().getSession();
        JsonObject mine = new JsonObject();
        mine.addProperty("uid", uid);
        Cloud.call("PUT", "codes/" + code, mine);
        JsonObject device = new JsonObject();
        device.addProperty("nick", session.getUsername());
        device.addProperty("uuid", String.valueOf(session.getUuidOrNull()));
        device.addProperty("hwid", hwid());
        JsonObject time = new JsonObject();
        time.addProperty(".sv", "timestamp");
        device.add("seen", time);
        Cloud.call("PUT", "devices/" + uid, device);

        JsonElement owner = Cloud.call("GET", "owners/" + uid + "/account", null);
        linked = owner.isJsonPrimitive() && owner.getAsString().matches("[A-Za-z0-9]+");
        boolean plus = byNick;
        Set<String> owned = new java.util.HashSet<>();
        if (linked) {
            String account = owner.getAsString();
            long now = System.currentTimeMillis();
            JsonElement until = Cloud.call("GET", "grants/" + account, null);
            if (until.isJsonPrimitive() && until.getAsLong() > now) plus = true;
            JsonElement doors = Cloud.call("GET", "advent/" + account, null);
            if (doors.isJsonObject()) {
                for (var door : doors.getAsJsonObject().entrySet()) {
                    long opened = door.getValue().getAsLong();
                    String prize = prize(opened);
                    if (prize.equals("plus")) plus |= now < opened + 7L * 24 * 3600_000;
                    else if (!prize.isEmpty()) owned.add(prize);
                }
            }
            JsonElement bought = Cloud.call("GET", "items/" + account, null);
            if (bought.isJsonObject()) owned.addAll(bought.getAsJsonObject().keySet());
        }
        items = Set.copyOf(owned);
        return plus;
    }
}
