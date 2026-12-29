package dev.neko;

import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Rich Presence over the local pipe of the Discord app: shows the server the player is on. */
public final class Discord {
    /** Application ID from discord.com/developers; "opt.discord" in the config overrides it. */
    private static final String APP_ID = "1587562673912942757";
    /** Discord fetches the picture itself, so it is taken from the public repository. */
    private static final String LOGO = "https://raw.githubusercontent.com/ser4phiiiim/FuraitoVis/main/logo.png";
    private static final long START = System.currentTimeMillis() / 1000;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Neko discord");
        thread.setDaemon(true);
        return thread;
    });

    private interface Pipe extends AutoCloseable {
        void write(byte[] data) throws IOException;
        void read() throws IOException;
    }

    private static Pipe pipe;
    private static String sent = "";
    private static int ticks;

    static void tick(MinecraftClient client) {
        String app = Config.extra.getProperty("opt.discord", APP_ID).trim();
        if (!app.matches("[0-9]{15,22}") || ticks++ % 200 != 0) return;
        String where = !Module.DISCORD.enabled ? null : client.world == null ? "В главном меню"
                : client.getCurrentServerEntry() == null ? "Одиночная игра" : "Сервер: " + client.getCurrentServerEntry().address;
        if (where != null) where += " | " + client.getSession().getUsername();
        String shown = where;
        WORKER.execute(() -> update(app, shown));
    }

    private static void update(String app, String where) {
        try {
            if (where == null) {
                close();
                return;
            }
            if (pipe != null && where.equals(sent)) return;
            if (pipe == null) {
                pipe = open();
                if (pipe == null) return;
                send(0, "{\"v\":1,\"client_id\":\"" + app + "\"}");
            }
            String state = where.replaceAll("[\"\\\\\\p{Cntrl}]", "");
            send(1, "{\"cmd\":\"SET_ACTIVITY\",\"nonce\":\"" + System.nanoTime() + "\",\"args\":{\"pid\":"
                    + ProcessHandle.current().pid() + ",\"activity\":{\"details\":\"Neko Visuals\",\"state\":\"" + state
                    + "\",\"assets\":{\"large_image\":\"" + LOGO + "\",\"large_text\":\"Neko Visuals\"}"
                    + ",\"timestamps\":{\"start\":" + START + "}}}}");
            sent = where;
        } catch (IOException e) {
            close();
        }
    }

    private static void send(int op, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        pipe.write(ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(op).putInt(body.length).put(body).array());
        pipe.read();
    }

    private static void close() {
        if (pipe != null) {
            try {
                pipe.close();
            } catch (Exception ignored) {
            }
        }
        pipe = null;
        sent = "";
    }

    private static Pipe open() {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        for (int i = 0; i < 10; i++) {
            try {
                if (windows) {
                    RandomAccessFile file = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                    return new Pipe() {
                        public void write(byte[] data) throws IOException {
                            file.write(data);
                        }
                        public void read() throws IOException {
                            byte[] head = new byte[8];
                            file.readFully(head);
                            file.readFully(new byte[Math.min(65536, ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(4))]);
                        }
                        public void close() throws IOException {
                            file.close();
                        }
                    };
                }
                String dir = System.getenv("XDG_RUNTIME_DIR");
                if (dir == null) dir = System.getenv("TMPDIR");
                Path path = Path.of(dir == null ? "/tmp" : dir, "discord-ipc-" + i);
                if (!Files.exists(path)) continue;
                SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);
                channel.connect(UnixDomainSocketAddress.of(path));
                return new Pipe() {
                    public void write(byte[] data) throws IOException {
                        ByteBuffer out = ByteBuffer.wrap(data);
                        while (out.hasRemaining()) channel.write(out);
                    }
                    public void read() throws IOException {
                        if (channel.read(ByteBuffer.allocate(65536)) < 0) throw new IOException("closed");
                    }
                    public void close() throws IOException {
                        channel.close();
                    }
                };
            } catch (IOException next) {
                // This number is not in use.
            }
        }
        return null;
    }
}
