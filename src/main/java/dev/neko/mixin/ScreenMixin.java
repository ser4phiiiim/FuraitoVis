package dev.neko.mixin;

import dev.neko.Menus;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
    @Shadow @Final @Mutable protected Text title;

    @Inject(method = "<init>*", at = @At("TAIL"), require = 0)
    private void neko$heading(CallbackInfo info) {
        if (title != null && Menus.restyles((Screen) (Object) this)) title = Menus.heading(title);
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void neko$background(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo info) {
        Screen screen = (Screen) (Object) this;
        if (!Menus.restyles(screen)) return;
        Menus.background(context, screen.width, screen.height);
        info.cancel();
    }
}
