package dev.neko.mixin;

import dev.neko.Menus;
import dev.neko.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SliderWidget.class)
public class SliderMixin {
    @Shadow protected double value;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true, require = 0)
    private void neko$slider(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo info) {
        if (!Module.CUSTOM_MENUS.enabled) return;
        Menus.slider(context, (ClickableWidget) (Object) this, value);
        info.cancel();
    }
}
