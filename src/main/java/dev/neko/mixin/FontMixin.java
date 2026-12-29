package dev.neko.mixin;

import dev.neko.Fonts;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.StyleSpriteSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TextRenderer.class)
public class FontMixin {
    @ModifyVariable(method = "getGlyphs", at = @At("HEAD"), argsOnly = true, require = 0)
    private StyleSpriteSource neko$font(StyleSpriteSource source) {
        return Fonts.swap(source);
    }
}
