package dev.furaito;

/** Options marked "Plus" work only for subscribers; others get the first one instead. */
final class Plus {
    static int limit(int chosen, int paid) {
        return chosen == paid && !Cloud.plus ? 0 : chosen;
    }
}
