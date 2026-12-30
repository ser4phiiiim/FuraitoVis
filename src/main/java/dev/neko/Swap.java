package dev.neko;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Runs as a small separate program after the game has closed: the jar of a running mod cannot be
 * replaced on Windows. Uses nothing but the JDK. Arguments: game pid, old jar, downloaded file, new jar.
 */
public final class Swap {
    public static void main(String[] args) throws Exception {
        ProcessHandle.of(Long.parseLong(args[0])).ifPresent(game -> game.onExit().join());
        Path old = Path.of(args[1]), fresh = Path.of(args[2]), target = Path.of(args[3]);
        for (int attempt = 0; attempt < 60; attempt++) {
            try {
                // Old first: if it stays locked, nothing new appears beside it.
                Files.deleteIfExists(old);
                Files.move(fresh, target, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException locked) {
                Thread.sleep(1000);
            }
        }
    }
}
