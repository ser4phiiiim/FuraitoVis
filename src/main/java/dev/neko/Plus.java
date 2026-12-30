package dev.neko;

/** What needs Neko Plus or a purchase. */
final class Plus {
    static int limit(int chosen, int paid) {
        return chosen == paid && !Cloud.plus ? 0 : chosen;
    }

    /** Null when the item (numbered from 1) may be worn, otherwise what it needs. */
    static String lock(Cosmetics.Category category, int item) {
        return switch (category.name() + item) {
            case "HAT18", "BACK13", "GLASSES10" -> Cloud.plus ? null : "Neko Plus";
            case "HAT19" -> Account.items.contains("dragon") ? null : "Платная";
            case "BACK14" -> Account.items.contains("phoenix") ? null : "Платная";
            case "SHOULDER9" -> Account.items.contains("drake") ? null : "Платная";
            default -> null;
        };
    }
}
