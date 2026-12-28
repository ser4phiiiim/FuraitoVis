package dev.furaito;

/**
 * Progress of an appear animation for something that is drawn every frame while visible:
 * a pause between frames means it has just appeared again.
 */
public final class Anim {
    private long start;
    private long last;

    public float progress(int millis) {
        long now = System.currentTimeMillis();
        if (now - last > 150) start = now;
        last = now;
        float p = Math.min(1f, (now - start) / (float) millis);
        float left = 1 - p;
        return 1 - left * left * left;
    }
}
