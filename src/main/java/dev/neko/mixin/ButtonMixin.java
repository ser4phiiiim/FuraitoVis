package dev.neko.mixin;

import dev.neko.Menus;
import dev.neko.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public class ButtonMixin {
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true, require = 0)
    private void neko$card(DrawContext context, CallbackInfo info) {
        if (!Module.CUSTOM_MENUS.enabled) return;
        Menus.button(context, (ClickableWidget) (Object) this);
        info.cancel();
    }
}
