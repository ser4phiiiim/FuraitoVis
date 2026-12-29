package dev.neko.mixin;

import dev.neko.Backgrounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Settings, resource packs, connecting and other menus get our picture instead of the panorama. */
@Mixin(Screen.class)
public class PanoramaMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void neko$picture(DrawContext context, float delta, CallbackInfo info) {
        Screen screen = (Screen) (Object) this;
        Backgrounds.draw(context, screen.width, screen.height);
        info.cancel();
    }
}
