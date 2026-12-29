package dev.neko;

import net.minecraft.text.StyleSpriteSource;
import net.minecraft.util.Identifier;

/** Custom Font: one chosen face in place of the game's font and the client's own two. */
public final class Fonts {
    private static final StyleSpriteSource[] FACES = {face("montserrat"), face("unbounded"), face("googlesans")};
    private static final StyleSpriteSource UI = face("ui");

    private static StyleSpriteSource.Font face(String name) {
        return new StyleSpriteSource.Font(Identifier.of("neko", name));
    }

    /** Which face is on, -1 when the module is off. */
    static int current() {
        return Module.CUSTOM_FONT.enabled ? Module.CUSTOM_FONT.setting(0) : -1;
    }

    public static StyleSpriteSource swap(StyleSpriteSource source) {
        int chosen = current();
        if (chosen < 0) return source;
        boolean ours = StyleSpriteSource.DEFAULT.equals(source) || UI.equals(source) || Ui.TITLE_FONT.equals(source);
        return ours ? FACES[chosen] : source;
    }
}
